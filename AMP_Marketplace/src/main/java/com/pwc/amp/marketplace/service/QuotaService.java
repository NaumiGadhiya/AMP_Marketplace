package com.pwc.amp.marketplace.service;

import com.pwc.amp.marketplace.config.ClientConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class QuotaService {
    private final ClientConfig clientConfig;

    public boolean checkAndIncrementQuota(String clientId, String requestType) {
        ClientConfig.Client client = findClient(clientId);

        if (client == null || client.getMonthlyQuotas() == null) {
            return true; // No quota enforcement
        }

        Integer quotaLimit = client.getMonthlyQuotas().get(requestType);
        if (quotaLimit == null) {
            return true; // No quota for this request type
        }

        int currentCount = client.getUsedQuotas()
                .getOrDefault(requestType, 0);

        if (currentCount >= quotaLimit) {
            return false; // Quota exceeded
        }

        // Atomic increment
        client.getUsedQuotas()
                .merge(requestType, 1, Integer::sum);

        return true;
    }

    public int getRemainingQuota(String clientId, String requestType) {
        ClientConfig.Client client = findClient(clientId);
        if (client == null) return -1;

        Integer limit = client.getMonthlyQuotas().get(requestType);
        if (limit == null) return -1;

        return limit - client.getUsedQuotas()
                .getOrDefault(requestType, 0);
    }

    private ClientConfig.Client findClient(String clientId) {
        return clientConfig.getClients().stream()
                .filter(c -> c.getClientId().equals(clientId))
                .findFirst()
                .orElse(null);
    }

    public Integer getTotalQuota(String clientId, String requestType) {
        ClientConfig.Client client = findClient(clientId);
        if (client == null || client.getMonthlyQuotas() == null) return null;
        return client.getMonthlyQuotas().get(requestType);
    }
}
