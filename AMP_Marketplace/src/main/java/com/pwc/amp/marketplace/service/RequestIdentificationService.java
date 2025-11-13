package com.pwc.amp.marketplace.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.pwc.amp.marketplace.config.ProviderConfig;
import com.pwc.amp.marketplace.dto.enums.ErrorCode;
import com.pwc.amp.marketplace.dto.request.CommonRequest;
import com.pwc.amp.marketplace.dto.response.CommonResponse;
import com.pwc.amp.marketplace.exception.GatewayException;
import com.pwc.amp.marketplace.exception.ProviderIntegrationException;
import com.pwc.amp.marketplace.provider.ProviderClient;
import com.pwc.amp.marketplace.service.postprocessing.DataPostProcessor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class RequestIdentificationService {

    private final ProviderService providerService;
    private final ClientService clientService;
    private final QuotaService quotaService;
    private final ObjectMapper objectMapper;
    private final Map<String, DataPostProcessor> postProcessors;

    /**
     * Processes request by routing it to appropriate providers,
     * handling transformations, success conditions, and post-processing.
     *
     * @param requestType         The type of request (e.g., "pan", "bank")
     * @param request             The common request object containing identifier and additional params
     * @param clientId            The authenticated client ID
     * @param internalApiEndpoint The internal API endpoint being called
     * @return CommonResponse containing processed data
     * @throws GatewayException             for gateway-level errors (authentication, validation, etc.)
     * @throws ProviderIntegrationException for provider-specific errors
     */
    public CommonResponse processRequest(String requestType, CommonRequest request,
                                         String clientId, String internalApiEndpoint)
            throws GatewayException, ProviderIntegrationException {

        // Get request ID from MDC context
        final String requestId = MDC.get("requestId");
        if (requestId == null) {
            log.error("No requestId found in MDC context");
        }

        try {
            // 1. Validate authentication context
            log.info("Validating authentication context");
            validateAuthentication(clientId);

            // 2. Check request type authorization
            log.info("Validating client authorization for {}", requestType);
            validateRequestTypeAuthorization(clientId, requestType);

            // 3. Validate quota availability 
            log.info("Checking quota availability for {} request", requestType);
            validateQuota(clientId, requestType);

            // 2. Get configured providers for this request type
            log.info("Getting configured providers for {}", requestType);
            List<ProviderConfig.Provider> providers = getConfiguredProviders(requestType);

            // 3. Process with each provider until success
            log.info("Processing with {} provider(s) for {}", providers.size(), requestType);
            return processWithProviders(requestType, request, clientId, internalApiEndpoint, providers, requestId);

        } catch (ProviderIntegrationException e) {
            // Log and rethrow provider errors with additional context
            logProviderError(e, requestType, clientId);
            throw e;
        } catch (GatewayException e) {
            // Log and rethrow gateway errors
            logGatewayError(e, requestType, clientId);
            throw e;
        } catch (Exception e) {
            // Convert unexpected errors to gateway errors
            logUnexpectedError(e, requestType, clientId);
            throw new GatewayException(
                    "Unexpected error processing request: " + e.getMessage(),
                    ErrorCode.INTERNAL_ERROR,
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    e
            );
        }
    }

    private void validateAuthentication(String clientId) throws GatewayException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getPrincipal() == null || !authentication.getPrincipal().equals(clientId)) {
            throw new GatewayException(
                    "Authentication context error for client: " + clientId,
                    ErrorCode.UNAUTHORIZED,
                    HttpStatus.UNAUTHORIZED
            );
        }
    }

    private void validateRequestTypeAuthorization(String clientId, String requestType) throws GatewayException {
        if (!clientService.isRequestTypeAllowed(clientId, requestType)) {
            throw new GatewayException(
                    "Client not authorized for this request type: " + requestType,
                    ErrorCode.FORBIDDEN,
                    HttpStatus.FORBIDDEN
            );
        }
    }

    private void validateQuota(String clientId, String requestType) throws GatewayException {
        if (!quotaService.checkAndIncrementQuota(clientId, requestType)) {
            int remaining = quotaService.getRemainingQuota(clientId, requestType);
            int totalQuota = quotaService.getTotalQuota(clientId, requestType);

            // Debug log for denied requests (already logged in QuotaService)
            log.info("Quota validation failed for {} - {}", clientId, requestType);

            throw new GatewayException(
                    String.format("Quota exceeded for %s. Used: %d/%d",
                            requestType,
                            totalQuota - remaining,
                            totalQuota),
                    ErrorCode.QUOTA_EXCEEDED,
                    HttpStatus.TOO_MANY_REQUESTS
            );
        }
        // Successful checks are already debug-logged in QuotaService
    }

    /**
     * Gets configured providers for the request type with validation
     */
    private List<ProviderConfig.Provider> getConfiguredProviders(String requestType) throws GatewayException {
        List<ProviderConfig.Provider> providers = providerService.getProviders(requestType);

        if (providers == null || providers.isEmpty()) {
            throw new GatewayException(
                    "No providers configured for request type: " + requestType,
                    ErrorCode.SERVICE_UNAVAILABLE,
                    HttpStatus.INTERNAL_SERVER_ERROR
            );
        }
        return providers;
    }

    /**
     * Processes request with each provider until success or all fail
     */
    private CommonResponse processWithProviders(String requestType, CommonRequest request,
                                                String clientId, String internalApiEndpoint,
                                                List<ProviderConfig.Provider> providers,
                                                String requestId)
            throws ProviderIntegrationException, GatewayException, JsonProcessingException {

        ProviderIntegrationException lastProviderException = null;

        for (ProviderConfig.Provider providerConfig : providers) {
            try {
                log.info("Attempting provider '{}' for request type '{}'",
                        providerConfig.getName(), requestType);

                // Process with current provider
                CommonResponse response = processWithProvider(requestType, clientId, request, internalApiEndpoint,
                        providerConfig, requestId
                );

                // If successful, return immediately
                if (response.isSuccess()) {
                    log.info("Success with provider {}", providerConfig.getName());
                    return response;
                }

            } catch (ProviderIntegrationException pie) {
                lastProviderException = pie;
                logProviderAttemptFailure(providerConfig, requestType, pie);
            }
        }

        // All providers failed - handle accordingly
        return handleAllProvidersFailed(requestType, clientId, lastProviderException);
    }

    /**
     * Processes request with a single provider
     */
    private CommonResponse processWithProvider(String requestType, String clientId, CommonRequest request,
                                               String internalApiEndpoint,
                                               ProviderConfig.Provider providerConfig,
                                               String requestId)
            throws ProviderIntegrationException, GatewayException, JsonProcessingException {

        // 1. Call provider
        ProviderClient client = providerService.getProviderClient(providerConfig);
        String providerName = Optional.ofNullable(providerConfig.getName()).orElse("");

        log.info("Provider: '{}', RequestType: '{}' - Going to Processing request for client {}", providerName, requestType.toUpperCase(), clientId);
        JsonNode transformedProviderResponse = client.call(request, internalApiEndpoint, requestType);

        // 2. Extract and validate response data
        log.info("Provider: '{}', RequestType: '{}' - Extracting response data", providerName, requestType.toUpperCase());
        ObjectNode finalData = extractResponseData(transformedProviderResponse, providerConfig);

        // 3. Evaluate success conditions
        log.info("Provider: '{}', RequestType: '{}' - Evaluating success conditions", providerName, requestType.toUpperCase());
        boolean success = evaluateSuccessConditions(transformedProviderResponse, providerConfig);
        String message = getResponseMessage(transformedProviderResponse, providerConfig, success);

        // 4. Apply post-processing
        log.info("Provider: '{}', RequestType: '{}' - Applying post-processing", providerName, requestType.toUpperCase());
        applyPostProcessing(finalData, request, providerConfig);

        // 5. Return appropriate response
        if (success) {
            return buildSuccessResponse(finalData, message, requestId);
        } else {
            throw buildProviderIntegrationException(
                    transformedProviderResponse, providerConfig, message
            );
        }
    }

    /**
     * Extracts and validates response data
     */
    private ObjectNode extractResponseData(JsonNode transformedResponse,
                                           ProviderConfig.Provider providerConfig) {
        return Optional.ofNullable(transformedResponse.get("data"))
                .filter(JsonNode::isObject)
                .map(node -> (ObjectNode) node)
                .orElseGet(() -> {
                    log.error("Provider '{}' response missing data object", providerConfig.getName());
                    return objectMapper.createObjectNode();
                });
    }

    /**
     * Evaluates provider-specific success conditions
     */
    private boolean evaluateSuccessConditions(JsonNode transformedResponse,
                                              ProviderConfig.Provider providerConfig) {
        ProviderConfig.SuccessConditions conditions = providerConfig.getSuccessConditions();

        if (conditions == null) {
            log.error("No success conditions defined for provider '{}'", providerConfig.getName());
            return true; // Assume success if no conditions defined
        }

        boolean statusMatch = evaluateCondition(
                transformedResponse,
                conditions.getStatusField(),
                conditions.getStatusCode(),
                "status",
                providerConfig
        );

        boolean codeMatch = conditions.getCodeField() == null || conditions.getSuccessCode() == null ||
                evaluateCondition(
                        transformedResponse,
                        conditions.getCodeField(),
                        conditions.getSuccessCode(),
                        "code",
                        providerConfig
                );

        return statusMatch && codeMatch;
    }

    /**
     * Evaluates a single condition field
     */
    private boolean evaluateCondition(JsonNode response, String fieldPath,
                                      String expectedValue, String conditionType,
                                      ProviderConfig.Provider providerConfig) {
        if (fieldPath == null || expectedValue == null) {
            return true;
        }

        JsonNode actualNode = response.at("/" + fieldPath.replace(".", "/"));
        if (actualNode.isMissingNode()) {
            log.error("Provider '{}' condition field '{}' not found",
                    providerConfig.getName(), fieldPath);
            return false;
        }

        String actualValue = actualNode.toString();
        boolean match = actualValue.contains(expectedValue); // Using contains for flexible matching

        log.info("Provider '{}' {} condition evaluation - field: {}, actual: {}, expected: {}, match: {}",
                providerConfig.getName(), conditionType, fieldPath, actualValue, expectedValue, match);

        return match;
    }

    /**
     * Gets appropriate response message
     */
    private String getResponseMessage(JsonNode transformedResponse,
                                      ProviderConfig.Provider providerConfig,
                                      boolean success) {
        JsonNode messageNode = transformedResponse.get("internalProviderMessage");
        if (messageNode != null && messageNode.isTextual()) {
            return messageNode.asText();
        }
        return success ? "Success from " + providerConfig.getName()
                : "Failure from " + providerConfig.getName();
    }

    /**
     * Applies all configured post-processing steps
     */
    private void applyPostProcessing(ObjectNode data, CommonRequest request,
                                     ProviderConfig.Provider providerConfig) {
        List<ProviderConfig.PostProcessingStep> steps = providerConfig.getPostProcessing();
        if (steps == null || steps.isEmpty()) {
            return;
        }

        log.info("Applying {} post-processing steps for provider '{}'",
                steps.size(), providerConfig.getName());

        for (ProviderConfig.PostProcessingStep step : steps) {
            try {
                DataPostProcessor processor = postProcessors.get(step.getType());
                if (processor != null) {
                    processor.process(data, request, step);
                } else {
                    log.error("No processor found for type '{}'", step.getType());
                }
            } catch (Exception e) {
                log.error("Error applying post-processor '{}': {}", step.getType(), e.getMessage(), e);
            }
        }
    }

    /**
     * Builds success response
     */
    private CommonResponse buildSuccessResponse(ObjectNode data, String message, String requestId) {
        return CommonResponse.builder()
                .success(true)
                .message(message)
                .data(data)
                .requestId(requestId)
                .build();
    }

    /**
     * Builds provider integration exception for failure cases
     */
    private ProviderIntegrationException buildProviderIntegrationException(
            JsonNode transformedResponse, ProviderConfig.Provider providerConfig, String message) {
        return new ProviderIntegrationException(
                message,
                providerConfig.getName(),
                HttpStatus.BAD_REQUEST.value(),
                transformedResponse.toString()
        );
    }

    /**
     * Handles case when all providers fail
     */
    private CommonResponse handleAllProvidersFailed(String requestType, String clientId,
                                                    ProviderIntegrationException lastException)
            throws ProviderIntegrationException, GatewayException {
        log.error("All providers failed for client '{}' and request type '{}'",
                clientId, requestType);

        if (lastException != null) {
            throw lastException;
        }

        throw new GatewayException(
                "All configured providers failed for request type: " + requestType,
                ErrorCode.PROVIDER_ERROR,
                HttpStatus.BAD_GATEWAY
        );
    }

    private void logProviderError(ProviderIntegrationException e, String requestType,
                                  String clientId) {
        log.error("Provider error for client '{}', type '{}': {} - Status: {}",
                clientId, requestType,
                e.getMessage(), e.getStatusCode());
    }

    private void logGatewayError(GatewayException e, String requestType,
                                 String clientId) {
        log.error("Gateway error for client '{}', type '{}': {}",
                clientId, requestType, e.getMessage());
    }

    private void logUnexpectedError(Exception e, String requestType,
                                    String clientId) {
        log.error("Unexpected error for client '{}', type '{}': {}",
                clientId, requestType, e.getMessage());
    }

    private void logProviderAttemptFailure(ProviderConfig.Provider provider,
                                           String requestType,
                                           ProviderIntegrationException e) {
        log.error("Provider '{}' failed for request type '{}': {}",
                provider.getName(), requestType, e.getMessage());
    }
}