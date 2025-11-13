package com.pwc.amp.marketplace.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.pwc.amp.marketplace.dto.enums.ErrorCode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponse {
    private boolean success = false;
    private String requestId;
    private int statusCode;
    private String message;
    private List<ErrorDetail> details;

    public static ErrorResponse fromException(Exception ex, ErrorCode errorCode, String requestId) {
        return ErrorResponse.builder()
                .success(false)
                .requestId(requestId)
                .statusCode(errorCode.getHttpStatus().value())
                .message(errorCode.getDescription())
                .details(List.of(ErrorDetail.builder()
                        .code(errorCode.getCode())
                        .message(ex.getMessage())
                        .build()))
                .build();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ErrorBody {
        private String code;
        private String message;
        private List<ErrorDetail> details;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ErrorDetail {
        private String field;
        private String code;
        private String message;
    }
}

