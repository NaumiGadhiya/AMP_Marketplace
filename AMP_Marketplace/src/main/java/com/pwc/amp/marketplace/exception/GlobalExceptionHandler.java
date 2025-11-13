package com.pwc.amp.marketplace.exception;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pwc.amp.marketplace.audit.AuditContext;
import com.pwc.amp.marketplace.audit.AuditContextHolder;
import com.pwc.amp.marketplace.dto.enums.ErrorCode;
import com.pwc.amp.marketplace.dto.response.ErrorResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final ObjectMapper objectMapper;

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleHttpMessageNotReadableException(
            HttpMessageNotReadableException ex) {

        String requestId = getRequestIdFromAuditContext();
        log.error("Schema validation error: {}", ex.getMessage());

        String errorMessage = "Invalid request format";
        List<ErrorResponse.ErrorDetail> details = new ArrayList<>();

        Throwable cause = ex.getCause();
        if (cause instanceof JsonMappingException jme) {
            errorMessage = jme.getOriginalMessage();

            // Extract field path (if available)
            List<JsonMappingException.Reference> path = jme.getPath();
            if (path != null && !path.isEmpty()) {
                for (JsonMappingException.Reference ref : path) {
                    if (ref.getFieldName() != null) {
                        details.add(ErrorResponse.ErrorDetail.builder()
                                .field(ref.getFieldName())
                                .code(ErrorCode.INVALID_SCHEMA.getCode())
                                .message("Unrecognized field: " + ref.getFieldName())
                                .build());
                    }
                }
            } else {
                details.add(ErrorResponse.ErrorDetail.builder()
                        .code(ErrorCode.INVALID_SCHEMA.getCode())
                        .message(errorMessage)
                        .build());
            }
        } else {
            // Fallback for other parsing errors (e.g. malformed JSON)
            details.add(ErrorResponse.ErrorDetail.builder()
                    .code(ErrorCode.INVALID_SCHEMA.getCode())
                    .message(errorMessage)
                    .build());
        }

        ErrorResponse errorResponse = ErrorResponse.builder()
                .success(false)
                .requestId(requestId)
                .statusCode(ErrorCode.INVALID_SCHEMA.getHttpStatus().value())
                .message(ErrorCode.INVALID_SCHEMA.getDescription())
                .details(details)
                .build();

        return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(SchemaValidationException.class)
    public ResponseEntity<ErrorResponse> handleSchemaValidationException(SchemaValidationException ex) {
        String requestId = getRequestIdFromAuditContext();
        log.error("Schema validation failed: {}", ex.getMessage());

        ErrorResponse response = ErrorResponse.builder()
                .success(false)
                .requestId(requestId)
                .statusCode(ErrorCode.INVALID_REQUEST.getHttpStatus().value())
                .message(ex.getMessage())
                .details(ex.getErrors())
                .build();

        return new ResponseEntity<>(response, ex.getHttpStatus());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        String requestId = getRequestIdFromAuditContext();
        log.error("Request validation failed: {}", ex.getMessage());

        List<ErrorResponse.ErrorDetail> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(fieldError -> ErrorResponse.ErrorDetail.builder()
                        .field(fieldError.getField())
                        .code(ErrorCode.INVALID_FORMAT.getCode())
                        .message(fieldError.getDefaultMessage())
                        .build())
                .collect(Collectors.toList());

        ErrorResponse response = ErrorResponse.builder()
                .success(false)
                .requestId(requestId)
                .statusCode(ErrorCode.INVALID_REQUEST.getHttpStatus().value())
                .message(ErrorCode.INVALID_REQUEST.getDescription())
                .details(errors)
                .build();

        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }

    private ResponseEntity<ErrorResponse> handleRateLimitError(ProviderIntegrationException ex, String requestId) {
        // Extract clean message from rate limit response
        String cleanMessage = extractRateLimitMessage(ex.getProviderResponse());

        // Build structured response
        ErrorResponse response = ErrorResponse.builder()
                .success(false)
                .requestId(requestId)
                .statusCode(ErrorCode.RATE_LIMIT_EXCEEDED.getHttpStatus().value())
                .message(ErrorCode.RATE_LIMIT_EXCEEDED.getDescription())
                .details(Collections.singletonList(
                        ErrorResponse.ErrorDetail.builder()
                                .code(ErrorCode.RATE_LIMIT_EXCEEDED.getCode())
                                .message("Rate limit exceeded")
//                                .message(cleanMessage)
                                .build()
                ))
                .build();

        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(response);
    }

    private String extractRateLimitMessage(String rawResponse) {
        // Handle different rate limit response formats
        if (rawResponse == null) {
            return "Too many requests";
        }

        // Try to extract request_id if present
        Pattern pattern = Pattern.compile("request_id:\\s*(\\S+)");
        Matcher matcher = pattern.matcher(rawResponse);
        if (matcher.find()) {
            return String.format("Rate limit exceeded (request_id: %s)", matcher.group(1));
        }

        // Fallback to first line of response
        return rawResponse.split("[\r\n]+")[0];
    }

    @ExceptionHandler(BusinessValidationException.class)
    public ResponseEntity<ErrorResponse> handleBusinessValidationException(BusinessValidationException ex) {
        String requestId = getRequestIdFromAuditContext();
        log.error("Business validation failed: {}", ex.getMessage());

        ErrorResponse response = ErrorResponse.fromException(ex, ErrorCode.INVALID_REQUEST, requestId);
        return new ResponseEntity<>(response, ex.getHttpStatus());
    }

    @ExceptionHandler(TransformationException.class)
    public ResponseEntity<ErrorResponse> handleTransformationException(TransformationException ex) {
        String requestId = getRequestIdFromAuditContext();
        log.error("Transformation failed: {}", ex.getMessage(), ex);

        ErrorResponse response = ErrorResponse.fromException(ex, ErrorCode.TRANSFORMATION_ERROR, requestId);
        return new ResponseEntity<>(response, ex.getHttpStatus());
    }

    @ExceptionHandler(ProviderIntegrationException.class)
    public ResponseEntity<ErrorResponse> handleProviderIntegrationException(ProviderIntegrationException ex) {
        String requestId = getRequestIdFromAuditContext();

        // Special handling for rate limit errors
        if (ex.getStatusCode() == 429) {
            return handleRateLimitError(ex, requestId);
        }

        try {
            JsonNode providerError = objectMapper.readTree(ex.getProviderResponse());
            ErrorResponse response = buildStructuredErrorResponse(ex, providerError, requestId);
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(response);

        } catch (Exception parseEx) {
            log.error("Failed to parse provider error response", parseEx);
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body(buildFallbackErrorResponse(ex, requestId));
        }
    }

    private ErrorResponse buildStructuredErrorResponse(ProviderIntegrationException ex,
                                                       JsonNode providerError,
                                                       String requestId) {
        // 1. Extract main error message (handles nested error objects)
        String providerMessage = extractNestedMessage(providerError, ex);

        // 2. Extract error code (checks multiple possible locations)
        String providerCode = extractProviderCode(providerError, ex);

        // 3. Build details list
        List<ErrorResponse.ErrorDetail> details = new ArrayList<>();

        // Add main error
        details.add(ErrorResponse.ErrorDetail.builder()
//                .code(ex.getProviderName() + "_" + providerCode)
                .code(ErrorCode.PROVIDER_ERROR.getCode())
                .message(providerMessage)
                .build());

        // Add additional error details
        extractAdditionalDetails(providerError, details);

        return ErrorResponse.builder()
                .success(false)
                .requestId(requestId)
                .statusCode(ErrorCode.PROVIDER_ERROR.getHttpStatus().value())
                .message(ErrorCode.PROVIDER_ERROR.getDescription())
                .details(details)
                .build();
    }

    private String extractNestedMessage(JsonNode node, ProviderIntegrationException ex) {
        // Check common message locations including nested 'error' objects
        List<String> messagePaths = Arrays.asList(
                "message", "error.message", "response_message",
                "error.response_message", "reason", "error.reason"
        );

        for (String path : messagePaths) {
            JsonNode messageNode = node.at("/" + path.replace(".", "/"));
            if (!messageNode.isMissingNode() && messageNode.isTextual()) {
                return messageNode.asText();
            }
        }
        return ex.getMessage();
    }

    private String extractProviderCode(JsonNode node, ProviderIntegrationException ex) {
        // Check common code locations including nested paths
        List<String> codePaths = Arrays.asList(
                "code", "error.code", "response_code",
                "error.response_code", "statusCode", "error.statusCode",
                "status", "error.status"
        );

        for (String path : codePaths) {
            JsonNode codeNode = node.at("/" + path.replace(".", "/"));
            if (!codeNode.isMissingNode()) {
                return codeNode.asText();
            }
        }
        return String.valueOf(ex.getStatusCode());
    }

    private void extractAdditionalDetails(JsonNode providerError, List<ErrorResponse.ErrorDetail> details) {
        // Check common locations for additional details
        List<String> detailPaths = Arrays.asList("metadata", "error.details", "errors", "error.errors");

        for (String path : detailPaths) {
            JsonNode detailsNode = providerError.at("/" + path.replace(".", "/"));
            if (!detailsNode.isMissingNode()) {
                if (detailsNode.isObject()) {
                    detailsNode.fields().forEachRemaining(entry -> {
                        if (entry.getValue().isValueNode()) {
                            details.add(ErrorResponse.ErrorDetail.builder()
                                    .field(entry.getKey())
                                    .code(ErrorCode.PROVIDER_ERROR.getCode())
                                    .message(entry.getValue().asText())
                                    .build());
                        }
                    });
                } else if (detailsNode.isArray()) {
                    detailsNode.forEach(item -> {
                        if (item.isObject()) {
                            details.add(ErrorResponse.ErrorDetail.builder()
                                    .field(item.path("field").asText(null))
//                                    .code(item.path("code").asText("PROVIDER_DETAIL"))
                                    .code(item.path("code").asText(ErrorCode.PROVIDER_ERROR.getCode()))
                                    .message(item.path("message").asText(""))
                                    .build());
                        }
                    });
                }
            }
        }
    }

    private ErrorResponse buildFallbackErrorResponse(ProviderIntegrationException ex, String requestId) {
        return ErrorResponse.builder()
                .success(false)
                .requestId(requestId)
                .statusCode(ErrorCode.PROVIDER_ERROR.getHttpStatus().value())
                .message(ex.getMessage())
                .details(Collections.singletonList(
                        ErrorResponse.ErrorDetail.builder()
                                .code(ErrorCode.PROVIDER_ERROR.getCode())
                                .message(ex.getProviderResponse())
                                .build()
                ))
                .build();
    }

    @ExceptionHandler(GatewayException.class)
    public ResponseEntity<ErrorResponse> handleGatewayException(GatewayException ex) {
        String requestId = getRequestIdFromAuditContext();
        log.error("Gateway error: {}", ex.getMessage());
        if (ex.getHttpStatus().value() == 429 && ex.getErrorCode().equals(ErrorCode.QUOTA_EXCEEDED)) {
            return handleQuotaLimitError(ex, requestId);
        }

        ErrorResponse response = ErrorResponse.builder()
                .success(false)
                .requestId(requestId)
                .statusCode(ex.getErrorCode().getHttpStatus().value())
                .message(ex.getMessage())
                .build();

        return new ResponseEntity<>(response, ex.getHttpStatus());
    }


    private ResponseEntity<ErrorResponse> handleQuotaLimitError(GatewayException ex, String requestId) {

        // Build structured response
        ErrorResponse response = ErrorResponse.builder()
                .success(false)
                .requestId(requestId)
                .statusCode(ErrorCode.QUOTA_EXCEEDED.getHttpStatus().value())
                .message(ErrorCode.QUOTA_EXCEEDED.getDescription())
                .details(Collections.singletonList(
                        ErrorResponse.ErrorDetail.builder()
                                .code(ErrorCode.QUOTA_EXCEEDED.getCode())
                                .message(ex.getMessage())
                                .build()
                ))
                .build();

        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception ex) {
        String requestId = getRequestIdFromAuditContext();
        log.error("Unexpected error: {}", ex.getMessage());

        ErrorResponse response = ErrorResponse.fromException(ex, ErrorCode.INTERNAL_ERROR, requestId);
        return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    private String getRequestIdFromAuditContext() {
        return Optional.ofNullable(AuditContextHolder.getContext())
                .map(AuditContext::getRequestId)
                .orElse("unknown-req-at-exception-handler");
    }
}