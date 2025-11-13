package com.pwc.amp.marketplace.mapper.request;

import com.pwc.amp.marketplace.dto.request.CommonRequest;
import com.pwc.amp.marketplace.dto.request.McaRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Mapper(componentModel = "spring")
public abstract class McaRequestMapper {

    @Mapping(target = "identifier", source = "company_id")
    @Mapping(target = "additionalParams", source = "additionalParams", qualifiedByName = "copyMap")
    public abstract CommonRequest toCommonRequest(McaRequest mcaRequest);

    @Named("copyMap")
    protected Map<String, String> copyMap(Map<String, String> originalMap) {
        return Optional.ofNullable(originalMap)
                .map(HashMap::new)
                .orElse(new HashMap<>());
    }
}