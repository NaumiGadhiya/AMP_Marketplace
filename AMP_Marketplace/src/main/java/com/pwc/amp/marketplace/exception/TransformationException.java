package com.pwc.amp.marketplace.exception;

import org.springframework.http.HttpStatus;

public class TransformationException  extends GatewayException {
    public TransformationException(String message) {
        super(message, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    public TransformationException(String message, Throwable cause) {
        super(message, HttpStatus.INTERNAL_SERVER_ERROR, cause);
    }
}
