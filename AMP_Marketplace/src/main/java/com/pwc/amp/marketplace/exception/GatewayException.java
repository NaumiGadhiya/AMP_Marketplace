package com.pwc.amp.marketplace.exception;

import com.pwc.amp.marketplace.dto.enums.ErrorCode;
import org.springframework.http.HttpStatus;

import java.util.Arrays;

public class GatewayException extends RuntimeException {
    private final HttpStatus httpStatus;
    private final ErrorCode errorCode;

    public GatewayException(String message, HttpStatus httpStatus) {
        this(message, httpStatus, null);
    }

    public GatewayException(String message, HttpStatus httpStatus, Throwable cause) {
        this(message, determineErrorCode(httpStatus), httpStatus, cause);
    }

    public GatewayException(String message,  ErrorCode errorCode, HttpStatus httpStatus) {
        this(message, errorCode, httpStatus, null);
    }

    public GatewayException(String message, ErrorCode errorCode, HttpStatus httpStatus, Throwable cause) {
        super(message, cause);
        this.httpStatus = httpStatus;
        this.errorCode = errorCode;
    }

    private static ErrorCode determineErrorCode(HttpStatus status) {
        return Arrays.stream(ErrorCode.values())
                .filter(code -> code.getHttpStatus() == status)
                .findFirst()
                .orElse(ErrorCode.INTERNAL_ERROR);
    }

    public HttpStatus getHttpStatus() { return httpStatus; }
    public ErrorCode getErrorCode() { return errorCode; }

}