package com.pwc.amp.marketplace.service.postprocessing;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.pwc.amp.marketplace.config.ProviderConfig;
import com.pwc.amp.marketplace.dto.request.CommonRequest;
import org.springframework.stereotype.Component;

@Component("ADD_IDENTIFIER")
public class AddIdentifierProcessor implements DataPostProcessor {

    @Override
    public void process(ObjectNode data, CommonRequest originalRequest, ProviderConfig.PostProcessingStep step) {
        if (step.getField() != null && !data.has(step.getField())) { // Only add if field not already present
            data.put(step.getField(), originalRequest.getIdentifier());
        }
    }

    @Override
    public String getType() {
        return "ADD_IDENTIFIER";
    }
}
