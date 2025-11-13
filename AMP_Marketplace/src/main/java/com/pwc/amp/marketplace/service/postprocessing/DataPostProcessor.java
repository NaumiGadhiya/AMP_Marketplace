package com.pwc.amp.marketplace.service.postprocessing;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.pwc.amp.marketplace.config.ProviderConfig;
import com.pwc.amp.marketplace.dto.request.CommonRequest;

public interface DataPostProcessor {
    /**
     * Processes the data node based on the post-processing step configuration.
     * @param data The JSON data node to modify.
     * @param originalRequest The original CommonRequest received by the gateway.
     * @param step The specific post-processing step configuration.
     */
    void process(ObjectNode data, CommonRequest originalRequest, ProviderConfig.PostProcessingStep step);

    /**
     * Returns the type string for this processor, matching the "type" field in providers.yml.
     */
    String getType();
}