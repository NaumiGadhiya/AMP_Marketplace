package com.pwc.amp.marketplace.dto.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PanRequest {
    @NotBlank(message = "PAN number cannot be empty")
    @Size(min = 10, max = 10, message = "PAN must be exactly 10 characters long")
    @Pattern(regexp = "^[A-Z]{5}[0-9]{4}[A-Z]{1}$",
            message = "Invalid PAN format")
    private String panNumber;

    @Valid
    private Map<@Size(max = 50) String, @Size(max = 100) String> additionalParams;
}