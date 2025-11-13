package com.pwc.amp.marketplace.mapper.response;

import com.fasterxml.jackson.databind.JsonNode;
import com.pwc.amp.marketplace.dto.response.CommonResponse;
import com.pwc.amp.marketplace.dto.response.DlResponse;
import com.pwc.amp.marketplace.util.Util;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public abstract class DlResponseMapper {

    @Mapping(target = "dlNumber", source = "data", qualifiedByName = "getDlNumber")
    @Mapping(target = "fullName", source = "data", qualifiedByName = "getFullName")
    @Mapping(target = "dob", source = "data", qualifiedByName = "getDob")
    @Mapping(target = "address", source = "data", qualifiedByName = "getAddress")
    @Mapping(target = "expiryDate", source = "data", qualifiedByName = "getExpiryDate")
    @Mapping(target = "issueDate", source = "data", qualifiedByName = "getIssueDate")
    @Mapping(target = "state", source = "data", qualifiedByName = "getState")
    @Mapping(target = "status", source = "data", qualifiedByName = "getStatus")
    @Mapping(target = "fatherOrHusbandName", source = "data", qualifiedByName = "getFatherOrHusbandName")
    @Mapping(target = "bloodGroup", source = "data", qualifiedByName = "getBloodGroup")
    @Mapping(target = "nonTransportValidity", source = "data", qualifiedByName = "getNonTransportValidity")
    @Mapping(target = "transportValidity", source = "data", qualifiedByName = "getTransportValidity")
    @Mapping(target = "vehicleCategoryDetails", source = "data", qualifiedByName = "getVehicleCategoryDetails")
    public abstract DlResponse toDlResponse(CommonResponse commonResponse);

    // Specific named mapping functions for each field
    @Named("getDlNumber")
    protected String getDlNumber(JsonNode data) {
        return Util.getText(data, "dlNumber");
    }

    @Named("getFullName")
    protected String getFullName(JsonNode data) {
        return Util.getText(data, "fullName");
    }

    @Named("getDob")
    protected String getDob(JsonNode data) {
        return Util.getText(data, "dob");
    }

    @Named("getAddress")
    protected JsonNode getAddress(JsonNode data) {
        return getJsonNode(data, "address");
    }

    @Named("getExpiryDate")
    protected String getExpiryDate(JsonNode data) {
        return Util.getText(data, "expiryDate");
    }

    @Named("getIssueDate")
    protected String getIssueDate(JsonNode data) {
        return Util.getText(data, "issueDate");
    }

    @Named("getState")
    protected String getState(JsonNode data) {
        return Util.getText(data, "state");
    }

    @Named("getStatus")
    protected String getStatus(JsonNode data) {
        return Util.getText(data, "status");
    }

    @Named("getFatherOrHusbandName")
    protected String getFatherOrHusbandName(JsonNode data) {
        return Util.getText(data, "fatherOrHusbandName");
    }

    @Named("getBloodGroup")
    protected String getBloodGroup(JsonNode data) {
        return Util.getText(data, "bloodGroup");
    }

    @Named("getNonTransportValidity")
    protected JsonNode getNonTransportValidity(JsonNode data) {
        return getJsonNode(data, "nonTransportValidity");
    }

    @Named("getTransportValidity")
    protected JsonNode getTransportValidity(JsonNode data) {
        return getJsonNode(data, "transportValidity");
    }

    @Named("getVehicleCategoryDetails")
    protected JsonNode getVehicleCategoryDetails(JsonNode data) {
        return getJsonNode(data, "vehicleCategoryDetails");
    }

    protected JsonNode getJsonNode(JsonNode node, String key) {
        return node != null && node.isObject() && node.has(key)
                ? node.get(key)
                : null;
    }
}