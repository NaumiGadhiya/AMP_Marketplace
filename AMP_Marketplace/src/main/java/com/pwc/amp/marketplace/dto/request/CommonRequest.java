package com.pwc.amp.marketplace.dto.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CommonRequest {
    @NotBlank(message = "Identifier cannot be empty")
    private String identifier;
    private Map<String, String> additionalParams;
    private String requestId;
}