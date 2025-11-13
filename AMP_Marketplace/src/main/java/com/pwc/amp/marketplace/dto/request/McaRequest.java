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
public class McaRequest {
    @NotBlank(message = "Company_id cannot be empty")
    @Size(min = 21, max = 21, message = "Company_id must be exactly 21 characters long")
    @Pattern(regexp = "^[A-Z]{1}[0-9]{5}[A-Z]{2}[0-9]{4}[A-Z]{3}[0-9]{6}$",
            message = "Invalid Company_id format")
    private String company_id;

    @Valid
    private Map<@Size(max = 50) String, @Size(max = 100) String> additionalParams;
}