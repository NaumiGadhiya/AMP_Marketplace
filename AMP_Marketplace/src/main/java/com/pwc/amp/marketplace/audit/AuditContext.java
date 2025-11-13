package com.pwc.amp.marketplace.audit;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuditContext {
    private String clientId;
    private String xApiKey;
    private String requestId;
}