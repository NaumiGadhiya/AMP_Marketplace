package com.pwc.amp.marketplace.exception;

import lombok.Getter;

@Getter
public class ProviderIntegrationException extends RuntimeException {
    private final int statusCode;
    private final String providerResponse;
    private final String providerName;

    public ProviderIntegrationException(String message, String providerName, int statusCode, String providerResponse, Throwable cause) {
        super(message, cause);
        this.providerName = providerName;
        this.statusCode = statusCode;
        this.providerResponse = providerResponse;
    }

    public ProviderIntegrationException(String message, String providerName, int statusCode, String providerResponse) {
        super(message);
        this.providerName = providerName;
        this.statusCode = statusCode;
        this.providerResponse = providerResponse;
    }
}