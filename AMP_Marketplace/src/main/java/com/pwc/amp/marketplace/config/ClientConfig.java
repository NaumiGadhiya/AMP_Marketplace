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
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ClientConfig {

    private List<Client> clients;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Client {
        private String clientId;
        private String apiKey;
        private List<String> allowedRequestTypes;

        //Quota configuration
        private Map<String, Integer> monthlyQuotas; // requestType -> max allowed
        private Map<String, Integer> usedQuotas = new ConcurrentHashMap<>(); // requestType -> count
    }

    @Configuration
    @Slf4j
    public static class ClientConfigLoader {

        private final ResourceLoader resourceLoader;
        private final Environment environment;

        public ClientConfigLoader(ResourceLoader resourceLoader, Environment environment) {
            this.resourceLoader = resourceLoader;
            this.environment = environment;
        }

        @Bean
        public ClientConfig clientConfig() {
            log.info("Manually loading ClientConfig from clients.yml...");
            Resource resource = resourceLoader.getResource("classpath:clients.yml");
            Yaml yaml = new Yaml();
            ClientConfig loadedClientConfig = new ClientConfig();

            try (InputStream inputStream = resource.getInputStream()) {
                // Parse the entire YAML file into a Map
                Map<String, Object> yamlData = yaml.load(inputStream);

                // Extract the 'clients' list from the loaded YAML data
                // This assumes 'clients' is the top-level key in your YAML
                Object clientsListObject = yamlData != null ? yamlData.get("clients") : null;

                if (clientsListObject instanceof List) {
                    List<Map<String, Object>> clientsMapList = (List<Map<String, Object>>) clientsListObject;
                    List<ClientConfig.Client> clients = clientsMapList.stream()
                            .map(clientMap -> {
                                ClientConfig.Client client = new ClientConfig.Client();
                                client.setClientId((String) clientMap.get("clientId"));
                                client.setApiKey((String) clientMap.get("apiKey"));
                                // Assuming allowedRequestTypes is a List<String>
                                client.setAllowedRequestTypes((List<String>) clientMap.get("allowedRequestTypes"));
                                // Load quota configurations
                                if (clientMap.containsKey("monthlyQuotas")) {
                                    Map<String, Integer> quotas = new ConcurrentHashMap<>();
                                    ((Map<String, Object>) clientMap.get("monthlyQuotas")).forEach(
                                            (k, v) -> quotas.put(k, v instanceof Integer ? (Integer) v : Integer.parseInt(v.toString()))
                                    );
                                    client.setMonthlyQuotas(quotas);
                                }

                                // Initialize empty used quotas map
                                client.setUsedQuotas(new ConcurrentHashMap<>());
                                return client;
                            })
                            .filter(Objects::nonNull) // Filter out any null clients if mapping fails
                            .collect(java.util.stream.Collectors.toList());
                    loadedClientConfig.setClients(clients);
                    log.info("Successfully loaded {} clients from clients.yml via manual parsing.", clients.size());
                } else {
                    log.error("clients.yml does not contain a 'clients' list at the top level, or it's not a list. " +
                            "Clients will not be loaded through manual parsing.");
                }

            } catch (IOException e) {
                log.error("Failed to load clients.yml from classpath: {}", e.getMessage(), e);
                // Optionally throw an exception if the config is critical for startup
                // throw new RuntimeException("Failed to load client configurations", e);
            } catch (Exception e) {
                log.error("Error parsing clients.yml or binding to ClientConfig: {}", e.getMessage(), e);
            }

            // Fallback check: if manual loading somehow failed, but properties are in Environment (unlikely now)
            // This is mostly for debugging. If clientConfig.getClients() is still null, it means manual load failed.
            if (loadedClientConfig.getClients() == null || loadedClientConfig.getClients().isEmpty()) {
                log.error("ClientConfig.clients is still empty after manual loading. " +
                        "Please ensure 'clients.yml' is correctly structured and accessible.");
            }

            return loadedClientConfig;
        }
    }
}
