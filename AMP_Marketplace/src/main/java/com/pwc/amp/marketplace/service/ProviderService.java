package com.pwc.amp.marketplace.service;

import com.pwc.amp.marketplace.config.ProviderConfig;
import com.pwc.amp.marketplace.provider.ProviderClient;
import com.pwc.amp.marketplace.provider.ProviderClientFactory;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProviderService {

    // Inject the ProviderConfig bean directly, populated by Spring
    private final ProviderConfig providerConfig;
    private final ProviderClientFactory providerClientFactory;

    // Map to store requestType -> List of sorted ProviderConfig.Provider
    private final Map<String, List<ProviderConfig.Provider>> requestTypeProviders = new ConcurrentHashMap<>();

    /**
     * Initializes provider configurations from the loaded ProviderConfig bean.
     * This method runs once after the bean has been constructed.
     */
    @PostConstruct
    public void init() {
        if (providerConfig.getRequestTypes() == null || providerConfig.getRequestTypes().isEmpty()) {
            log.error("No request types defined in provider configuration. Ensure 'providers.yml' is correctly configured and accessible.");
            return;
        }

        try {
            // Populate the lookup map from the injected ProviderConfig
            requestTypeProviders.putAll(providerConfig.getRequestTypes().stream()
                    .collect(Collectors.toConcurrentMap(
                            ProviderConfig.RequestType::getName,
                            requestType -> requestType.getProviders().stream()
                                    .sorted(Comparator.comparingInt(ProviderConfig.Provider::getPriority))
                                    .collect(Collectors.toList())
                    )));
            log.info("Successfully loaded provider configurations for {} request types.", requestTypeProviders.size());
            log.info("Loaded Request Types: {}", requestTypeProviders.keySet());
        } catch (Exception e) {
            log.error("Failed to process provider configurations during initialization: {}", e.getMessage(), e);
            // This indicates a critical configuration issue, re-throw as unchecked to fail fast on startup
            throw new IllegalStateException("Failed to initialize provider configurations.", e);
        }
    }

    /**
     * Retrieves a list of configured providers for a given request type, sorted by priority.
     *
     * @param requestType The type of request (e.g., "pan", "bank").
     * @return A sorted list of ProviderConfig.Provider objects, or an empty list if none found.
     */
    public List<ProviderConfig.Provider> getProviders(String requestType) {
        List<ProviderConfig.Provider> providers = requestTypeProviders.get(requestType.toLowerCase()); // Ensure case-insensitive lookup
        if (providers == null || providers.isEmpty()) {
            log.error("No providers found or configured for request type: '{}'.", requestType);
            return Collections.emptyList(); // Return empty list instead of null
        }
        log.info("Found {} providers for request type '{}'.", providers.size(), requestType);
        return providers;
    }

    /**
     * Creates and returns a ProviderClient instance for the given provider configuration.
     *
     * @param providerConfig The configuration for a specific provider.
     * @return A ProviderClient instance.
     */
    public ProviderClient getProviderClient(ProviderConfig.Provider providerConfig) {
        return providerClientFactory.createClient(providerConfig);
    }
}