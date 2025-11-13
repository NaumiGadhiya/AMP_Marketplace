package com.pwc.amp.marketplace.mapper.request;

import com.pwc.amp.marketplace.dto.request.BankRequest;
import com.pwc.amp.marketplace.dto.request.CommonRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Mapper(componentModel = "spring")
public abstract class BankRequestMapper {

    @Mapping(target = "identifier", source = "accountNumber")
    @Mapping(target = "additionalParams", source = "bankRequest", qualifiedByName = "mapBankAdditionalParams")
    public abstract CommonRequest toCommonRequest(BankRequest bankRequest);

    @Named("mapBankAdditionalParams")
    protected Map<String, String> mapBankAdditionalParams(BankRequest bankRequest) {
        Map<String, String> params = Optional.ofNullable(bankRequest.getAdditionalParams())
                .map(HashMap::new)
                .orElse(new HashMap<>());
        // Add IFSC and AccountHolderName to additionalParams
        if (bankRequest.getIfsc() != null) {
            params.put("ifsc", bankRequest.getIfsc());
        }
        if (bankRequest.getAccountHolderName() != null) {
            params.put("name", bankRequest.getAccountHolderName());
        }
        return params;
    }
}