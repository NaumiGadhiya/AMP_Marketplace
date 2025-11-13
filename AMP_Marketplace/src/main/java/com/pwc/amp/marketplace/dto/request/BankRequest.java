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
public class BankRequest {
    @NotBlank(message = "Account number cannot be empty")
    @Size(min = 9, max = 18, message = "Account number must be between 9 and 18 characters")
    @Pattern(regexp = "^[0-9]+$", message = "Account number must contain only digits")
    private String accountNumber;

    @NotBlank(message = "IFSC code cannot be empty")
    @Size(min = 11, max = 11, message = "IFSC code must be 11 characters long")
    @Pattern(regexp = "^[A-Z]{4}0[A-Z0-9]{6}$",
            message = "IFSC code must be in format AAAA0XXXXXX (4 letters, 0, 6 alphanumeric)")
    private String ifsc;

    @Size(max = 100, message = "Account holder name cannot exceed 100 characters")
    @Pattern(regexp = "^[a-zA-Z .'-]+$", message = "Invalid characters in account holder name")
    private String accountHolderName;

    @Valid
    private Map<@Size(max = 50) String, @Size(max = 100) String> additionalParams;
}