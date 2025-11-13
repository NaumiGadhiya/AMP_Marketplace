package com.pwc.amp.marketplace.config;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.util.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ProviderConfig {

    private List<RequestType> requestTypes;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RequestType {
        private String name;
        private List<Provider> providers;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Provider {
        private String name;
        private String baseUrl;
        private AuthConfig auth;
        private Map<String, String> endpoints;
        private int priority;
        private String transformationSpec;
        private SuccessConditions successConditions;
        private List<PostProcessingStep> postProcessing;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AuthConfig {
        private String type;
        private String apiKey;
        private Map<String, String> headers;
        // If your auth config has nested objects like postProcessing within it (as seen in your logs)
        // you'll need to define those nested classes here, similar to how Provider has AuthConfig.
        // For example:
        // private List<PostProcessingStep> postProcessing; // based on your logs: providers[0].providers[2].auth.postProcessing
        // private SuccessConditions successConditions; // based on your logs: providers[0].providers[2].auth.successConditions
        // private Map<String, String> endpoints; // based on your logs: providers[0].providers[2].auth.endpoints
        // private String transformationSpec; // based on your logs: providers[0].providers[2].auth.transformationSpec
        // private int priority; // based on your logs: providers[0].providers[2].auth.priority
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SuccessConditions {
        private String statusField;
        private String statusCode;
        private String codeField;
        private String successCode;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PostProcessingStep {
        private String type;
        private String field;
        private String paramName;
        private List<String> inputFormats;
        private String outputFormat;
    }

    @Configuration
    @Slf4j
    public static class ProviderConfigLoader {

        private final ResourceLoader resourceLoader;
        private final Environment environment;

        public ProviderConfigLoader(ResourceLoader resourceLoader, Environment environment) {
            this.resourceLoader = resourceLoader;
            this.environment = environment;
        }

        @Bean
        public ProviderConfig providerConfig() {
            log.info("Manually loading ProviderConfig from providers.yml...");
            Resource resource = resourceLoader.getResource("classpath:providers.yml");
            Yaml yaml = new Yaml();
            ProviderConfig loadedProviderConfig = new ProviderConfig();

            try (InputStream inputStream = resource.getInputStream()) {
                Map<String, Object> yamlData = yaml.load(inputStream);

                Object requestTypesListObject = yamlData != null ? yamlData.get("requestTypes") : null;

                if (requestTypesListObject instanceof List) {
                    List<Map<String, Object>> requestTypesMapList = (List<Map<String, Object>>) requestTypesListObject;
                    List<ProviderConfig.RequestType> requestTypes = new ArrayList<>();

                    for (Map<String, Object> requestTypeMap : requestTypesMapList) {
                        ProviderConfig.RequestType requestType = new ProviderConfig.RequestType();
                        requestType.setName((String) requestTypeMap.get("name"));

                        Object providersListObject = requestTypeMap.get("providers");
                        if (providersListObject instanceof List) {
                            List<Map<String, Object>> providersMapList = (List<Map<String, Object>>) providersListObject;
                            List<ProviderConfig.Provider> providers = new ArrayList<>();

                            for (Map<String, Object> providerMap : providersMapList) {
                                ProviderConfig.Provider provider = new ProviderConfig.Provider();
                                provider.setName((String) providerMap.get("name"));
                                provider.setBaseUrl((String) providerMap.get("baseUrl"));

                                // Safely get Map<String, String> for endpoints
                                provider.setEndpoints(getMapOfStringString(providerMap, "endpoints"));

                                // Safely get Integer for priority, provide a default if null
                                Object priorityObject = providerMap.get("priority");
                                if (priorityObject instanceof Integer) {
                                    provider.setPriority((Integer) priorityObject);
                                } else {
                                    // Default value if priority is missing or not an Integer
                                    provider.setPriority(0); // or null if your field is Integer instead of int
                                    log.error("Provider '{}' has missing or invalid 'priority'. Defaulting to 0.", provider.getName());
                                }

                                provider.setTransformationSpec((String) providerMap.get("transformationSpec"));

                                // AuthConfig
                                Object authMapObject = providerMap.get("auth");
                                if (authMapObject instanceof Map) {
                                    Map<String, Object> authMap = (Map<String, Object>) authMapObject;
                                    ProviderConfig.AuthConfig authConfig = new ProviderConfig.AuthConfig();
                                    authConfig.setType((String) authMap.get("type"));
                                    authConfig.setApiKey((String) authMap.get("apiKey"));
                                    authConfig.setHeaders(getMapOfStringString(authMap, "headers")); // Safely get headers
                                    provider.setAuth(authConfig);
                                }

                                // SuccessConditions
                                Object successConditionsMapObject = providerMap.get("successConditions");
                                if (successConditionsMapObject instanceof Map) {
                                    provider.setSuccessConditions(parseSuccessConditionsMap((Map<String, Object>) successConditionsMapObject));
                                }

                                // PostProcessing
                                Object postProcessingListObject = providerMap.get("postProcessing");
                                if (postProcessingListObject instanceof List) {
                                    provider.setPostProcessing(parsePostProcessingList((List<Map<String, Object>>) postProcessingListObject));
                                }

                                providers.add(provider);
                            }
                            requestType.setProviders(providers);
                        }
                        requestTypes.add(requestType);
                    }
                    loadedProviderConfig.setRequestTypes(requestTypes);
                    log.info("Successfully loaded {} request types from providers.yml via manual parsing.", requestTypes.size());
                } else {
                    log.error("providers.yml does not contain a 'requestTypes' list at the top level, or it's not a list. " +
                            "Provider configurations will not be loaded through manual parsing.");
                }

            } catch (IOException e) {
                log.error("Failed to load providers.yml from classpath: {}", e.getMessage(), e);
                throw new RuntimeException("Failed to load provider configurations", e);
            } catch (Exception e) {
                log.error("Error parsing providers.yml or binding to ProviderConfig: {}", e.getMessage(), e);
                throw new RuntimeException("Error processing provider configurations", e);
            }

            if (loadedProviderConfig.getRequestTypes() == null || loadedProviderConfig.getRequestTypes().isEmpty()) {
                log.error("ProviderConfig.requestTypes is still empty after manual loading. " +
                        "Please ensure 'providers.yml' is correctly structured and accessible.");
            }

            return loadedProviderConfig;
        }

        // Helper method to parse SuccessConditions
        private ProviderConfig.SuccessConditions parseSuccessConditionsMap(Map<String, Object> map) {
            ProviderConfig.SuccessConditions sc = new ProviderConfig.SuccessConditions();
            sc.setStatusField((String) map.get("statusField"));
            sc.setStatusCode((String) map.get("statusCode"));
            sc.setCodeField((String) map.get("codeField"));
            sc.setSuccessCode((String) map.get("successCode"));
            return sc;
        }

        // Helper method to parse PostProcessingStep list
        private List<ProviderConfig.PostProcessingStep> parsePostProcessingList(List<Map<String, Object>> list) {
            if (list == null) {
                return Collections.emptyList(); // Return empty list instead of null
            }
            return list.stream()
                    .map(stepMap -> {
                        ProviderConfig.PostProcessingStep step = new ProviderConfig.PostProcessingStep();
                        step.setType((String) stepMap.get("type"));
                        step.setField((String) stepMap.get("field"));
                        step.setParamName((String) stepMap.get("paramName"));
                        // Safely cast to List<String> for inputFormats, handle null
                        Object inputFormatsObject = stepMap.get("inputFormats");
                        if (inputFormatsObject instanceof List) {
                            step.setInputFormats((List<String>) inputFormatsObject);
                        } else {
                            step.setInputFormats(Collections.emptyList()); // Default to empty list
                        }
                        step.setOutputFormat((String) stepMap.get("outputFormat"));
                        return step;
                    })
                    .filter(Objects::nonNull)
                    .collect(java.util.stream.Collectors.toList());
        }

        // New helper method to safely get Map<String, String>
        private Map<String, String> getMapOfStringString(Map<String, Object> parentMap, String key) {
            Object value = parentMap.get(key);
            if (value instanceof Map) {
                try {
                    // This cast is inherently unsafe at compile time if Map contains non-String values,
                    // but common in YAML parsing. Runtime check is best.
                    return (Map<String, String>) value;
                } catch (ClassCastException e) {
                    log.error("Value for key '{}' is a Map but contains non-String values. Returning empty Map.", key, e);
                    return Collections.emptyMap();
                }
            }
            return Collections.emptyMap(); // Return empty map if key not found or not a map
        }
    }
}
