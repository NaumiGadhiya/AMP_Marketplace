package com.pwc.amp.marketplace.mapper.response;

import com.fasterxml.jackson.databind.JsonNode;
import com.pwc.amp.marketplace.dto.response.CommonResponse;
import com.pwc.amp.marketplace.dto.response.McaResponse;
import com.pwc.amp.marketplace.util.Util;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public abstract class McaResponseMapper {

    @Mapping(target = "cin", source = "data", qualifiedByName = "getCin")
    @Mapping(target = "companyName", source = "data", qualifiedByName = "getCompanyName")
    @Mapping(target = "companyStatus", source = "data", qualifiedByName = "getCompanyStatus")
    @Mapping(target = "dateOfIncorporation", source = "data", qualifiedByName = "getDateOfIncorporation")
    @Mapping(target = "registeredAddress", source = "data", qualifiedByName = "getRegisteredAddress")
    @Mapping(target = "companyCategory", source = "data", qualifiedByName = "getCompanyCategory")
    @Mapping(target = "companySubCategory", source = "data", qualifiedByName = "getCompanySubCategory")
    @Mapping(target = "classOfCompany", source = "data", qualifiedByName = "getClassOfCompany")
    @Mapping(target = "authorizedCapital", source = "data", qualifiedByName = "getAuthorizedCapital")
    @Mapping(target = "paidUpCapital", source = "data", qualifiedByName = "getPaidUpCapital")
    @Mapping(target = "activityCode", source = "data", qualifiedByName = "getActivityCode")
    @Mapping(target = "activityDescription", source = "data", qualifiedByName = "getActivityDescription")
    @Mapping(target = "latestFilingDate", source = "data", qualifiedByName = "getLatestFilingDate")
    public abstract McaResponse toMcaResponse(CommonResponse commonResponse);

    // Specific named mapping functions for each field
    @Named("getCin")
    protected String getCin(JsonNode data) {
        return Util.getText(data, "cin");
    }

    @Named("getCompanyName")
    protected String getCompanyName(JsonNode data) {
        return Util.getText(data, "companyName");
    }

    @Named("getCompanyStatus")
    protected String getCompanyStatus(JsonNode data) {
        return Util.getText(data, "companyStatus");
    }

    @Named("getDateOfIncorporation")
    protected String getDateOfIncorporation(JsonNode data) {
        return Util.getText(data, "dateOfIncorporation");
    }

    @Named("getRegisteredAddress")
    protected String getRegisteredAddress(JsonNode data) {
        return Util.getText(data, "registeredAddress");
    }

    @Named("getCompanyCategory")
    protected String getCompanyCategory(JsonNode data) {
        return Util.getText(data, "companyCategory");
    }

    @Named("getCompanySubCategory")
    protected String getCompanySubCategory(JsonNode data) {
        return Util.getText(data, "companySubCategory");
    }

    @Named("getClassOfCompany")
    protected String getClassOfCompany(JsonNode data) {
        return Util.getText(data, "classOfCompany");
    }

    @Named("getAuthorizedCapital")
    protected String getAuthorizedCapital(JsonNode data) {
        return Util.getText(data, "authorizedCapital");
    }

    @Named("getPaidUpCapital")
    protected String getPaidUpCapital(JsonNode data) {
        return Util.getText(data, "paidUpCapital");
    }

    @Named("getActivityCode")
    protected String getActivityCode(JsonNode data) {
        return Util.getText(data, "activityCode");
    }

    @Named("getActivityDescription")
    protected String getActivityDescription(JsonNode data) {
        return Util.getText(data, "activityDescription");
    }

    @Named("getLatestFilingDate")
    protected String getLatestFilingDate(JsonNode data) {
        return Util.getText(data, "latestFilingDate");
    }

    protected JsonNode getJsonNode(JsonNode node, String key) {
        return node != null && node.isObject() && node.has(key)
                ? node.get(key)
                : null;
    }
}