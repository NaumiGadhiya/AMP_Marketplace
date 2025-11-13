package com.pwc.amp.marketplace.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class McaResponse {
    private String cin;
    private String companyName;
    private String companyStatus;
    private String dateOfIncorporation;
    private String registeredAddress;
    private String companyCategory;
    private String companySubCategory;
    private String classOfCompany;
    private String authorizedCapital;
    private String paidUpCapital;
    private String activityCode;
    private String activityDescription;
    private String latestFilingDate;
    // Add other fields as needed based on your JOLT transformation output for MCA
}
