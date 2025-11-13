package com.pwc.amp.marketplace.mapper.request;

import com.pwc.amp.marketplace.dto.request.CommonRequest;
import com.pwc.amp.marketplace.dto.request.DlRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Mapper(componentModel = "spring")
public abstract class DlRequestMapper {

    @Mapping(target = "identifier", source = "dlNumber")
    @Mapping(target = "additionalParams", source = "dlRequest", qualifiedByName = "mapDlAdditionalParams")
    public abstract CommonRequest toCommonRequest(DlRequest dlRequest);

    @Named("mapDlAdditionalParams")
    protected Map<String, String> mapDlAdditionalParams(DlRequest dlRequest) {
        Map<String, String> params = Optional.ofNullable(dlRequest.getAdditionalParams())
                .map(HashMap::new)
                .orElse(new HashMap<>());
        // Add DOB to additionalParams
        if (dlRequest.getDob() != null) {
            params.put("dob", dlRequest.getDob());
        }
        return params;
    }
}