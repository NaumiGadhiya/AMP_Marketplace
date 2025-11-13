package com.pwc.amp.marketplace.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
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
public class DlResponse {
    private String dlNumber;
    private String fullName;
    private String dob; // Formatted date
    private JsonNode address; // Can be array of objects
    private String expiryDate; // Formatted date
    private String issueDate; // Formatted date
    private String state;
    private String status;
    private String fatherOrHusbandName;
    private String bloodGroup;
    private JsonNode nonTransportValidity; // Object with from/to dates
    private JsonNode transportValidity; // Object with from/to dates
    private JsonNode vehicleCategoryDetails; // Array of objects
    // Add other fields as needed based on your JOLT transformation output for DL
}
