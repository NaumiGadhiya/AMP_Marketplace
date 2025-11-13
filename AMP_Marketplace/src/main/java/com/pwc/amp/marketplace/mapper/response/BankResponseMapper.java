package com.pwc.amp.marketplace.mapper.response;

import com.fasterxml.jackson.databind.JsonNode;
import com.pwc.amp.marketplace.dto.response.BankResponse;
import com.pwc.amp.marketplace.dto.response.CommonResponse;
import com.pwc.amp.marketplace.util.Util;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public abstract class BankResponseMapper {

    @Mapping(target = "accountNumber", source = "data", qualifiedByName = "getAccountNumber")
    @Mapping(target = "ifsc", source = "data", qualifiedByName = "getIfsc")
    @Mapping(target = "accountHolderName", source = "data", qualifiedByName = "getAccountHolderName")
    @Mapping(target = "bankName", source = "data", qualifiedByName = "getBankName")
    @Mapping(target = "branchName", source = "data", qualifiedByName = "getBranchName")
    public abstract BankResponse toBankResponse(CommonResponse commonResponse);

    // Specific named mapping functions for each field
    @Named("getAccountNumber")
    protected String getAccountNumber(JsonNode data) {
        return Util.getText(data, "accountNumber");
    }

    @Named("getIfsc")
    protected String getIfsc(JsonNode data) {
        return Util.getText(data, "ifsc");
    }

    @Named("getAccountHolderName")
    protected String getAccountHolderName(JsonNode data) {
        return Util.getText(data, "accountHolderName");
    }

    @Named("getBankName")
    protected String getBankName(JsonNode data) {
        return Util.getText(data, "bankName");
    }

    @Named("getBranchName")
    protected String getBranchName(JsonNode data) {
        return Util.getText(data, "branchName");
    }
}