package com.pwc.amp.marketplace.mapper.response;

import com.fasterxml.jackson.databind.JsonNode;
import com.pwc.amp.marketplace.dto.response.CommonResponse;
import com.pwc.amp.marketplace.dto.response.PanResponse;
import com.pwc.amp.marketplace.util.Util;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

/**
 * MapStruct Mapper interface for converting CommonResponse to PanResponse.
 * Uses custom methods to extract data from JsonNode.
 */
@Mapper(componentModel = "spring")
public abstract class PanResponseMapper {

    @Mapping(target = "name", source = "data", qualifiedByName = "getName")
    @Mapping(target = "panNumber", source = "data", qualifiedByName = "getPanNumber")
    @Mapping(target = "dob", source = "data", qualifiedByName = "getDob")
    public abstract PanResponse toPanResponse(CommonResponse commonResponse);

    @Named("getName")
    protected String getName(JsonNode data) {
        return Util.getText(data, "name");
    }

    @Named("getPanNumber")
    protected String getPanNumber(JsonNode data) {
        return Util.getText(data, "panNumber");
    }

    @Named("getDob")
    protected String getDob(JsonNode data) {
        return Util.getText(data, "dob");
    }
}
