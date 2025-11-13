package com.pwc.amp.marketplace.exception;

import com.fasterxml.jackson.databind.JsonNode;
import com.pwc.amp.marketplace.dto.response.ErrorResponse;
import org.springframework.http.HttpStatus;

import java.util.List;

public class SchemaValidationException  extends GatewayException {
    private final List<ErrorResponse.ErrorDetail> errors;

    public SchemaValidationException(String message, List<ErrorResponse.ErrorDetail> errors) {
        super(message, HttpStatus.BAD_REQUEST);
        this.errors = errors;
    }

    public List<ErrorResponse.ErrorDetail> getErrors() {
        return errors;
    }
}