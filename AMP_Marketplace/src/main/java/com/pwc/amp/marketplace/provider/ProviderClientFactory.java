package com.pwc.amp.marketplace.provider;

import com.bazaarvoice.jolt.Chainr;
import com.bazaarvoice.jolt.JsonUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pwc.amp.marketplace.config.ProviderConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProviderClientFactory {

    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;
    private final ResourceLoader resourceLoader;

    // Cache for JOLT response transformers
    private final Map<String, Chainr> joltResponseTransformers = new ConcurrentHashMap<>();
    // Cache for JOLT request transformers (new map for clarity, or combine)
    private final Map<String, Chainr> joltRequestTransformers = new ConcurrentHashMap<>();


    public ProviderClient createClient(ProviderConfig.Provider providerConfig) {
        // Lazily load and cache JOLT response transformers
        Chainr responseTransformer = joltResponseTransformers.computeIfAbsent(
                providerConfig.getTransformationSpec(),
                specPath -> loadJoltTransformer(specPath) // Use helper method
        );

        // Lazily load and cache JOLT request transformers (can be the same spec file)
        Chainr requestTransformer = joltRequestTransformers.computeIfAbsent(
                providerConfig.getTransformationSpec(),
                specPath -> loadJoltTransformer(specPath) // Use helper method
        );

        // Pass both transformers to the ProviderClient constructor
        return new ProviderClient(providerConfig, objectMapper, responseTransformer, requestTransformer, restTemplate);
    }

    // helper method to load JOLT spec from classpath
    private Chainr loadJoltTransformer(String specPath) {
        try {
            Resource resource = resourceLoader.getResource(specPath);
            if (!resource.exists()) {
                throw new RuntimeException("JOLT spec file not found: " + specPath);
            }
            try (InputStream is = resource.getInputStream()) {
                // JsonUtils.jsonToObject directly converts InputStream to Map/List
                Object spec = JsonUtils.jsonToObject(is);
                log.info("Successfully loaded JOLT spec from: {}", specPath);
                return Chainr.fromSpec(spec);
            }
        } catch (Exception e) {
            log.error("Failed to load JOLT spec from {}: {}", specPath, e.getMessage(), e);
            throw new RuntimeException("Unable to load JOLT spec from: " + specPath, e);
        }
    }
}
