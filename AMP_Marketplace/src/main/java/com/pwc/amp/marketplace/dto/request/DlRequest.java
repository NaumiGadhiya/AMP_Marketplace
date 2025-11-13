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
public class DlRequest {
    @NotBlank(message = "Driving License number cannot be empty")
//    @Size(min = 8, max = 15, message = "DL number must be between 8 and 15 characters")
//    @Pattern(regexp = "^[A-Za-z0-9-]+$", message = "Invalid DL number format")
    @Size(min = 15, max = 16, message = "DL number must be 15-16 characters long")
    @Pattern(regexp = "^[A-Z]{2}[0-9]{2}[0-9]{4}[0-9]{7}$",
            message = "Invalid DL format. Expected format: SSRRYYYYNNNNNNN (State-RTO-Year-Serial)")
    private String dlNumber;

    @NotBlank(message = "dob cannot be empty")
    @Pattern(regexp = "^(0[1-9]|[12][0-9]|3[01])-(0[1-9]|1[012])-(19|20)\\d\\d$",
            message = "DOB must be in DD-MM-YYYY format")
    private String dob;

    @Valid
    private Map<@Size(max = 50) String, @Size(max = 100) String> additionalParams;
}