package com.pwc.amp.marketplace.service;

import com.pwc.amp.marketplace.config.ClientConfig;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClientService {

    // Inject the ClientConfig bean directly, populated by Spring
    private final ClientConfig clientConfig;

    // Maps for quick lookup
    private final Map<String, List<String>> clientAllowedRequestTypes = new ConcurrentHashMap<>();
    private final Map<String, String> apiKeyToClientId = new ConcurrentHashMap<>();

    /**
     * Initializes client configurations from the loaded ClientConfig bean.
     * This method runs once after the bean has been constructed.
     */
    @PostConstruct
    public void init() {
        if (clientConfig.getClients() == null || clientConfig.getClients().isEmpty()) {
            log.error("No client configurations found. Ensure 'clients.yml' is correctly configured and accessible.");
            return;
        }

        try {
            // Populate the lookup maps from the injected ClientConfig
            clientAllowedRequestTypes.putAll(clientConfig.getClients().stream()
                    .collect(Collectors.toMap(
                            ClientConfig.Client::getClientId,
                            ClientConfig.Client::getAllowedRequestTypes
                    )));

            apiKeyToClientId.putAll(clientConfig.getClients().stream()
                    .collect(Collectors.toMap(
                            ClientConfig.Client::getApiKey,
                            ClientConfig.Client::getClientId
                    )));

            log.info("Successfully loaded client configurations for {} clients.", clientConfig.getClients().size());
            log.info("Loaded Client IDs: {}", clientAllowedRequestTypes.keySet());
        } catch (Exception e) {
            log.error("Failed to process client configurations during initialization: {}", e.getMessage(), e);
            // This indicates a critical configuration issue, re-throw as unchecked to fail fast on startup
            throw new IllegalStateException("Failed to initialize client configurations.", e);
        }
    }

    /**
     * Retrieves the client ID associated with a given API key.
     *
     * @param apiKey The API key provided by the client.
     * @return The client ID if found, otherwise null.
     */
    public String getClientIdByApiKey(String apiKey) {
        String clientId = apiKeyToClientId.get(apiKey);
        if (clientId == null) {
            log.info("Attempted to find client for unknown API Key (hashed): {}", apiKey.hashCode());
        }
        return clientId;
    }

    /**
     * Checks if a specific request type is allowed for a given client.
     *
     * @param clientId    The ID of the client.
     * @param requestType The type of request (e.g., "pan", "bank").
     * @return true if the request type is allowed for the client, false otherwise.
     */
    public boolean isRequestTypeAllowed(String clientId, String requestType) {
        List<String> allowedTypes = clientAllowedRequestTypes.getOrDefault(clientId, Collections.emptyList());
        boolean isAllowed = allowedTypes.contains(requestType.toLowerCase()); // Ensure case-insensitive check
        if (!isAllowed) {
            log.error("Client '{}' is not allowed to access request type '{}'. Allowed types: {}", clientId, requestType, allowedTypes);
        } else {
            log.info("Client '{}' is authorized for request type '{}'.", clientId, requestType);
        }
        return isAllowed;
    }
}