package com.pwc.amp.marketplace.dto.enums;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
    // Schema validation errors
    INVALID_REQUEST("INVALID_REQUEST", "Request validation failed", HttpStatus.BAD_REQUEST),
    MISSING_FIELD("MISSING_FIELD", "Required field is missing", HttpStatus.BAD_REQUEST),
    INVALID_FORMAT("INVALID_FORMAT", "Field format is invalid", HttpStatus.BAD_REQUEST),
    INVALID_SCHEMA("INVALID_SCHEMA", "Requested schema is invalid", HttpStatus.BAD_REQUEST),


    // Authentication errors
    UNAUTHORIZED("UNAUTHORIZED", "Authentication failed", HttpStatus.UNAUTHORIZED),
    FORBIDDEN("FORBIDDEN", "Access denied", HttpStatus.FORBIDDEN),

    // Provider errors
    PROVIDER_ERROR("PROVIDER_ERROR", "Provider service error", HttpStatus.BAD_GATEWAY),
    PROVIDER_TIMEOUT("PROVIDER_TIMEOUT", "Provider service timeout", HttpStatus.GATEWAY_TIMEOUT),
    PROVIDER_UNAVAILABLE("PROVIDER_UNAVAILABLE", "Provider service unavailable", HttpStatus.SERVICE_UNAVAILABLE),

    // Transformation errors
    TRANSFORMATION_ERROR("TRANSFORMATION_ERROR", "Data transformation failed", HttpStatus.INTERNAL_SERVER_ERROR),
    REQUEST_TRANSFORMATION_FAILED("REQUEST_TRANSFORMATION_FAILED", "Request transformation failed", HttpStatus.BAD_REQUEST),
    RESPONSE_TRANSFORMATION_FAILED("RESPONSE_TRANSFORMATION_FAILED", "Response transformation failed", HttpStatus.BAD_GATEWAY),
    UNSUPPORTED_TRANSFORMATION("UNSUPPORTED_TRANSFORMATION", "Unsupported transformation type", HttpStatus.UNPROCESSABLE_ENTITY),

    RATE_LIMIT_EXCEEDED("RATE_LIMIT_EXCEEDED", "API rate limit exceeded", HttpStatus.TOO_MANY_REQUESTS),
    QUOTA_EXCEEDED("QUOTA_EXCEEDED", "Request quota exceeded", HttpStatus.TOO_MANY_REQUESTS),

    // System errors
    INTERNAL_ERROR("INTERNAL_ERROR", "Internal server error", HttpStatus.INTERNAL_SERVER_ERROR),
    SERVICE_UNAVAILABLE("SERVICE_UNAVAILABLE", "Service temporarily unavailable", HttpStatus.SERVICE_UNAVAILABLE);


    private final String code;
    private final String description;
    private final HttpStatus httpStatus;

    ErrorCode(String code, String description, HttpStatus httpStatus) {
        this.code = code;
        this.description = description;
        this.httpStatus = httpStatus;
    }

    // Getters
    public String getCode() { return code; }
    public String getDescription() { return description; }
    public HttpStatus getHttpStatus() { return httpStatus; }
}