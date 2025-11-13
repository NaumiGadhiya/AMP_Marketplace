package com.pwc.amp.marketplace.provider;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.jayway.jsonpath.Configuration;
import com.jayway.jsonpath.Option;
import com.jayway.jsonpath.spi.json.JacksonJsonNodeJsonProvider;
import com.jayway.jsonpath.spi.mapper.JacksonMappingProvider;
import com.pwc.amp.marketplace.audit.AuditLogger;
import com.pwc.amp.marketplace.config.ProviderConfig;
import com.pwc.amp.marketplace.dto.request.CommonRequest;
import com.pwc.amp.marketplace.exception.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.bazaarvoice.jolt.Chainr;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.*;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;

@Slf4j
@RequiredArgsConstructor
public class ProviderClient {

    private final ProviderConfig.Provider providerConfig;
    private final ObjectMapper objectMapper;
    private final Chainr responseTransformer;
    private final Chainr requestTransformer;
    private final RestTemplate restTemplate;

    private final Configuration jsonPathConfig = Configuration.builder()
            .jsonProvider(new JacksonJsonNodeJsonProvider())
            .mappingProvider(new JacksonMappingProvider())
            .options(Option.DEFAULT_PATH_LEAF_TO_NULL)
            .build();


    /**
     * Calls the third-party provider, applies JOLT transformations, and evaluates success conditions.
     *
     * @param commonRequest       The incoming common request.
     * @param internalApiEndpoint The path of the internal API endpoint that initiated this request.
     * @return The JOLT-transformed response from the provider if successful.
     * @throws GatewayException             if there's a problem with request/response serialization/deserialization.
     * @throws ProviderIntegrationException if the provider returns a non-successful business status or HTTP error.
     */
    public JsonNode call(CommonRequest commonRequest, String internalApiEndpoint, String requestType) throws ProviderIntegrationException, TransformationException, JsonProcessingException {
        String providerName = providerConfig.getName();
        log.info("Provider: '{}', RequestType: '{}' - Preparing request", providerName, requestType.toUpperCase());
        String requestId = commonRequest.getRequestId();

        String providerEndpointPath = providerConfig.getEndpoints().get("fetch"); // This is the provider's endpoint path
        if (providerEndpointPath == null) {
            log.error("Provider: '{}', RequestType: '{}' - No endpoint configured", providerName, requestType.toUpperCase());
            throw new GatewayException("No endpoint configured for provider " + providerName, HttpStatus.BAD_REQUEST);
        }
        String fullProviderUrl = providerConfig.getBaseUrl() + providerEndpointPath; // This is the provider's full URL

        log.info("Provider: '{}', RequestType: '{}' - Preparing request for URL: {}", providerName, requestType.toUpperCase(), fullProviderUrl);

        log.info("Provider: '{}', RequestType: '{}' - Transforming request payload", providerName, requestType.toUpperCase());
        Map<String, Object> commonRequestMap = objectMapper.convertValue(commonRequest, Map.class);
        log.info("Provider: '{}', RequestType: '{}' - commonRequestMap : {}", providerName, requestType.toUpperCase(), objectMapper.writeValueAsString(commonRequestMap));
        Map<String, Object> joltInput = Map.of("request", commonRequestMap);

        JsonNode transformedRequestNode = null;
        String transformedRequestJson = null;

        try {
            Object transformedRequestObject = requestTransformer.transform(joltInput);
            transformedRequestNode = objectMapper.convertValue(transformedRequestObject, JsonNode.class);
            log.info("Provider: '{}', RequestType: '{}' - Transformed request: {}", providerName, requestType.toUpperCase(), transformedRequestNode);
            transformedRequestJson = transformedRequestNode.toString();
            log.info("Provider: '{}', RequestType: '{}' - Request body (after JOLT transform): {}",
                    providerName, requestType.toUpperCase(), transformedRequestJson);
        } catch (Exception e) {
            log.error("Provider: '{}', RequestType: '{}' -Request transformation failed: {}", providerName, requestType.toUpperCase(), e.getMessage());
            throw new TransformationException("Request transformation failed: " + e.getMessage(), e);
        }

        log.info("Provider: '{}', RequestType: '{}' - Calling provider API: {}", providerName, requestType.toUpperCase(), fullProviderUrl);
        log.info("Provider: '{}', RequestType: '{}' - Request body (after JOLT transform): {}", providerName, requestType.toUpperCase(), transformedRequestJson);

        String rawResponseBody = null;
        int httpStatusCode = 0;
        JsonNode finalTransformedResponseNode = null;

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            if (providerConfig.getAuth() != null && providerConfig.getAuth().getHeaders() != null) {
                providerConfig.getAuth().getHeaders().forEach(headers::add);
                log.info("Provider: '{}' - Added custom headers : {}", providerName, headers);
            }

            HttpEntity<String> requestEntity = new HttpEntity<>(transformedRequestJson, headers);
            ResponseEntity<String> responseEntity = restTemplate.exchange(
                    fullProviderUrl,
                    HttpMethod.POST,
                    requestEntity,
                    String.class
            );


            log.info("Provider: '{}', RequestType: '{}' - Provider response status: {}", providerName, requestType.toUpperCase(), responseEntity.getStatusCode());
            rawResponseBody = responseEntity.getBody();
            httpStatusCode = responseEntity.getStatusCode().value();
            log.info("Provider: '{}', RequestType: '{}' - Raw provider response: {}", providerName, requestType.toUpperCase(), rawResponseBody);

            log.info("Provider: '{}', RequestType: '{}' -  HTTP Status: {}",
                    providerName, requestType.toUpperCase(), httpStatusCode);
            log.info("Provider: '{}', RequestType: '{}' - Raw Response Body: {}",
                    providerName, requestType.toUpperCase(), rawResponseBody);

            Map<String, Object> providerResponseMap = objectMapper.readValue(rawResponseBody, Map.class);
            Map<String, Object> joltResponseInput = Map.of("response", providerResponseMap);

            log.info("Provider: '{}', RequestType: '{}' - Transforming provider response", providerName, requestType.toUpperCase());
            try {
                Object transformedResponseObject = responseTransformer.transform(joltResponseInput);
                finalTransformedResponseNode = objectMapper.convertValue(transformedResponseObject, JsonNode.class);

                if (finalTransformedResponseNode == null) {
                    log.error("Provider: '{}', RequestType: '{}' - Response transformation returned null", providerName, requestType.toUpperCase());
                    throw new TransformationException("Response transformation returned null");
                }
                log.info("Provider: '{}', RequestType: '{}' - Transformed Response Body (after JOLT): {}",
                        providerName, requestType.toUpperCase(), finalTransformedResponseNode.toString());

                log.info("Provider: '{}', RequestType: '{}' - Evaluating business success conditions", providerName, requestType.toUpperCase());
                boolean success = evaluateBusinessSuccessCondition(finalTransformedResponseNode, providerConfig.getSuccessConditions(), requestId, providerName);

                if (success) {
                    log.info("Provider: '{}', RequestType: '{}' - request successful", providerName, requestType.toUpperCase());
//                    AuditLogger.log(internalApiEndpoint, providerName, HttpMethod.POST.name(), httpStatusCode, finalTransformedResponseNode);
                    AuditLogger.log(internalApiEndpoint, providerName, HttpMethod.POST.name(), httpStatusCode);
                    return finalTransformedResponseNode;
                } else {
                    String errorMessage = Optional.ofNullable(finalTransformedResponseNode.get("internalProviderMessage"))
                            .map(JsonNode::asText)
                            .orElse("Provider reported non-success without a specific message.");
                    log.error("Provider: '{}', RequestType: '{}' - Provider Business logic failure: {}", providerName, requestType.toUpperCase(), errorMessage);
                    String errorCode = Optional.ofNullable(finalTransformedResponseNode.get("internalProviderCode"))
                            .map(JsonNode::asText)
                            .orElse("UNKNOWN_CODE");

                    log.error("Provider: '{}', RequestType: '{}' -  Business logic failure (HTTP {}): Code: '{}', Message: '{}'. Transformed body: {}",
                            providerName, requestType.toUpperCase(), httpStatusCode, errorCode, errorMessage, finalTransformedResponseNode.toString());

                    // Audit Log for Business Failure
//                    AuditLogger.log(internalApiEndpoint, fullProviderUrl, HttpMethod.POST.name(), httpStatusCode, finalTransformedResponseNode);
                    AuditLogger.log(internalApiEndpoint, providerName, HttpMethod.POST.name(), httpStatusCode);
                    throw new ProviderIntegrationException(
                            "Provider " + providerName + " returned non-successful business status. Code: " + errorCode + ", Message: " + errorMessage,
                            providerName,
                            httpStatusCode,
                            finalTransformedResponseNode.toString()
                    );
                }
            } catch (Exception e) {
                log.error("Provider: '{}', RequestType: '{}' - Response transformation failed: {}", providerName, requestType.toUpperCase(), e.getMessage());
                throw new TransformationException("Response transformation failed: " + e.getMessage(), e);
            }
        } catch (HttpClientErrorException | HttpServerErrorException e) {
            log.error("Provider: '{}', RequestType: '{}' -  Provider HTTP error: {} - {}", providerName, requestType.toUpperCase(), e.getStatusCode(), e.getMessage());
            handleHttpError(e, internalApiEndpoint, providerName);
        } catch (ResourceAccessException e) {
            log.error("Provider: '{}', RequestType: '{}' -  Provider connection error: {}", providerName, requestType.toUpperCase(), e.getMessage());
            throw new ProviderIntegrationException(
                    "Provider connection error: " + e.getMessage(),
                    providerConfig.getName(),
                    HttpStatus.GATEWAY_TIMEOUT.value(),
                    "Connection timeout or error",
                    e
            );
        } catch (JsonProcessingException e) {
            log.error("Provider: '{}', RequestType: '{}' -  JSON processing error: {}", providerName, requestType.toUpperCase(), e.getMessage());
            throw new TransformationException("JSON processing error: " + e.getMessage(), e);
        } catch (Exception e) {
            log.error("Provider: '{}', RequestType: '{}' -  Unexpected provider error: {}", providerName, requestType.toUpperCase(), e.getMessage(), e);
            throw new ProviderIntegrationException(
                    "Unexpected provider error: " + e.getMessage(),
                    providerConfig.getName(),
                    HttpStatus.INTERNAL_SERVER_ERROR.value(),
                    "Unexpected error",
                    e
            );
        }
        throw new GatewayException("Unexpected execution flow: no return or exception occurred", HttpStatus.INTERNAL_SERVER_ERROR);
    }

    private void handleHttpError(HttpStatusCodeException e, String internalApiEndpoint, String providerName)
            throws ProviderIntegrationException {
        try {
            String errorBody = e.getResponseBodyAsString();
            JsonNode errorNode = isJson(errorBody)
                    ? objectMapper.readTree(errorBody)
                    : objectMapper.createObjectNode().put("message", errorBody);

            AuditLogger.log(internalApiEndpoint, providerName, HttpMethod.POST.name(), e.getStatusCode().value());
//            AuditLogger.log(internalApiEndpoint, providerName, HttpMethod.POST.name(), e.getStatusCode().value(), errorNode);

            throw new ProviderIntegrationException(
                    "Provider returned HTTP error: " + e.getStatusCode(),
                    providerConfig.getName(),
                    e.getStatusCode().value(),
                    errorNode.toString(),
                    e
            );
        } catch (Exception parseEx) {
            throw new ProviderIntegrationException(
                    "Provider returned HTTP error but response parsing failed: " + e.getMessage(),
                    providerConfig.getName(),
                    e.getStatusCode().value(),
                    e.getResponseBodyAsString(),
                    e
            );
        }
    }

    /**
     * Evaluates the business success conditions based on the transformed response from the provider.
     * This method is now robust to different JSON node types (text, boolean, number, array).
     *
     * @param transformedResponse The transformed (standardized) JSON response from the provider.
     * @param conditions          The success conditions defined in the provider configuration.
     * @param requestId           The unique request ID.
     * @param providerName        The name of the provider.
     * @return true if all success conditions are met, false otherwise.
     */
    private boolean evaluateBusinessSuccessCondition(JsonNode transformedResponse, ProviderConfig.SuccessConditions conditions, String requestId, String providerName) {
        if (conditions == null) {
            log.error("Provider: '{}' - No success conditions defined. Defaulting to business failure.",
                    providerName);
            return false;
        }

        boolean statusMatch = true; // Assume true if statusField/statusCode are not defined
        boolean codeMatch = true;   // Assume true if codeField/successCode are not defined

        // Evaluate Status Condition
        if (conditions.getStatusField() != null && conditions.getStatusCode() != null) {
            try {
                // Use .at() for JsonPath-like navigation on JsonNode
                JsonNode statusNode = transformedResponse.at("/" + conditions.getStatusField().replace(".", "/"));

                if (statusNode.isMissingNode()) {
                    log.error("Provider: '{}' - Success condition statusField '{}' not found in transformed response. Assuming no match.",
                            providerName, conditions.getStatusField());
                    statusMatch = false;
                } else if (statusNode.isTextual()) {
                    statusMatch = statusNode.asText().equalsIgnoreCase(conditions.getStatusCode());
                } else if (statusNode.isBoolean()) {
                    statusMatch = String.valueOf(statusNode.asBoolean()).equalsIgnoreCase(conditions.getStatusCode());
                } else if (statusNode.isNumber()) {
                    statusMatch = String.valueOf(statusNode.asInt()).equalsIgnoreCase(conditions.getStatusCode());
                } else if (statusNode.isArray()) {
                    statusMatch = false; // Reset to false, will be true if a match is found in array
                    for (JsonNode element : statusNode) {
                        if (element.isTextual() && element.asText().equalsIgnoreCase(conditions.getStatusCode())) {
                            statusMatch = true;
                            break;
                        }
                    }
                } else {
                    // Node exists but is not a recognized scalar or array type for comparison
                    log.error("Provider: '{}' - Status field '{}' is of unexpected JSON type: {}. Assuming no match.",
                            providerName, conditions.getStatusField(), statusNode.getNodeType());
                    statusMatch = false;
                }
                log.info("Provider: '{}' - Status field '{}' value: '{}', Expected: '{}', Match: {}",
                        providerName, conditions.getStatusField(),
                        statusNode.toPrettyString(), conditions.getStatusCode(), statusMatch);
            } catch (Exception e) {
                log.error("Provider: '{}' - Error evaluating success status field '{}': {}",
                        providerName, conditions.getStatusField(), e.getMessage(), e);
                statusMatch = false;
            }
        }

        // Evaluate Code Condition
        if (conditions.getCodeField() != null && conditions.getSuccessCode() != null) {
            try {
                JsonNode codeNode = transformedResponse.at("/" + conditions.getCodeField().replace(".", "/"));

                if (codeNode.isMissingNode()) {
                    log.error("Provider: '{}' - Success condition codeField '{}' not found in transformed response. Assuming no match.",
                            providerName, conditions.getCodeField());
                    codeMatch = false;
                } else if (codeNode.isTextual()) {
                    codeMatch = codeNode.asText().equalsIgnoreCase(conditions.getSuccessCode());
                } else if (codeNode.isBoolean()) {
                    codeMatch = String.valueOf(codeNode.asBoolean()).equalsIgnoreCase(conditions.getSuccessCode());
                } else if (codeNode.isNumber()) {
                    codeMatch = String.valueOf(codeNode.asInt()).equalsIgnoreCase(conditions.getSuccessCode());
                } else if (codeNode.isArray()) {
                    codeMatch = false; // Reset to false, will be true if a match is found in array
                    for (JsonNode element : codeNode) {
                        if (element.isTextual() && element.asText().equalsIgnoreCase(conditions.getSuccessCode())) {
                            codeMatch = true;
                            break;
                        }
                    }
                } else {
                    // Node exists but is not a recognized scalar or array type for comparison
                    log.error("Provider: '{}' - Code field '{}' is of unexpected JSON type: {}. Assuming no match.",
                            providerName, conditions.getCodeField(), codeNode.getNodeType());
                    codeMatch = false;
                }
                log.info("Provider: '{}' - Code field '{}' value: '{}', Expected: '{}', Match: {}",
                        providerName, conditions.getCodeField(),
                        codeNode.toPrettyString(), conditions.getSuccessCode(), codeMatch);
            } catch (Exception e) {
                log.error("Provider: '{}' - Error evaluating success code field '{}': {}",
                        providerName, conditions.getCodeField(), e.getMessage(), e);
                codeMatch = false;
            }
        }

        log.info("Provider: '{}' - Business success condition met. Status match: {}, Code match: {}. Overall: {}",
                providerName, statusMatch, codeMatch, (statusMatch && codeMatch));

        return statusMatch && codeMatch;
    }

    private boolean isJson(String input) {
        try {
            final JsonParser parser = objectMapper.getFactory().createParser(input);
            while (parser.nextToken() != null) {
            }
            return true;
        } catch (IOException e) {
            return false;
        }
    }
}