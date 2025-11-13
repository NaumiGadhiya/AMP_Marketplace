package com.pwc.amp.marketplace.exception;

import org.springframework.http.HttpStatus;

public class BusinessValidationException  extends GatewayException {
    public BusinessValidationException(String message) {
        super(message, HttpStatus.BAD_REQUEST);
    }
}
