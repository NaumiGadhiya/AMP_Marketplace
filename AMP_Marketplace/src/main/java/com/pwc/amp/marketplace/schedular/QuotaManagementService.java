package com.pwc.amp.marketplace.schedular;

import com.pwc.amp.marketplace.config.ClientConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class QuotaManagementService {
    private final ClientConfig clientConfig;

    @Scheduled(cron = "0 0 0 1 * ?") // Midnight on 1st of month
    public void resetAllQuotas() {
        clientConfig.getClients().forEach(client -> {
            if (client.getUsedQuotas() != null) {
                client.getUsedQuotas().clear();
            }
        });
        log.info("Reset quotas for {} clients", clientConfig.getClients().size());
    }

    // Optional: Add manual reset endpoint for admin
//    @Transactional
//    public void reseltQuotasForClient(String clientId) {
//        clientConfig.getClients().stream()
//                .filter(c -> c.getClientId().equals(clientId))
//                .findFirst()
//                .ifPresent(client -> {
//                    client.getUsedQuotas().clear();
//                    log.info("Reset quotas for client: {}", clientId);
//                });
//    }
}
