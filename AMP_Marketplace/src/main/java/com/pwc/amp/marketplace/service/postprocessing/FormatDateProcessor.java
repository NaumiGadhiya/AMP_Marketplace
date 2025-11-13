package com.pwc.amp.marketplace.service.postprocessing;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.pwc.amp.marketplace.config.ProviderConfig;
import com.pwc.amp.marketplace.dto.request.CommonRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

@Component("FORMAT_DATE")
@Slf4j
public class FormatDateProcessor implements DataPostProcessor {

    @Override
    public void process(ObjectNode data, CommonRequest originalRequest, ProviderConfig.PostProcessingStep step) {
        if (step.getField() != null && data.has(step.getField())) {
            String rawValue = data.get(step.getField()).toString();
            if (rawValue == null || rawValue.trim().isEmpty() || step.getInputFormats() == null || step.getInputFormats().isEmpty()) {
                return; // Nothing to format
            }

            DateTimeFormatter outputFormatter = getOutputFormatter(step.getOutputFormat());

            for (String format : step.getInputFormats()) {
                try {
                    DateTimeFormatter inputFormatter = DateTimeFormatter.ofPattern(format);
                    String formattedValue = LocalDate.parse(rawValue, inputFormatter).format(outputFormatter);
                    data.put(step.getField(), formattedValue);
                    return; // Successfully formatted, exit
                } catch (DateTimeParseException ignored) {
                    // Try next format
                }
            }
            log.error("Could not parse date value '{}' for field '{}' with any configured format. Returning raw value.", rawValue, step.getField());
            // If no format matches, leave the raw value as is (data.put is not called)
        }
    }

    private DateTimeFormatter getOutputFormatter(String outputFormatType) {
        if (outputFormatType == null || outputFormatType.isEmpty()) {
            return DateTimeFormatter.ISO_LOCAL_DATE; // Default
        }
        try {
            return DateTimeFormatter.ofPattern(outputFormatType);
        } catch (IllegalArgumentException e) {
            switch (outputFormatType.toUpperCase()) {
                case "ISO_LOCAL_DATE":
                    return DateTimeFormatter.ISO_LOCAL_DATE;
                case "ISO_DATE": // For example, if you want full ISO date including time
                    return DateTimeFormatter.ISO_DATE;
                // Add more standard format cases as needed
                default:
                    log.error("Unknown output date format type: {}. Defaulting to ISO_LOCAL_DATE.", outputFormatType);
                    return DateTimeFormatter.ISO_LOCAL_DATE;
            }
        }
    }

    @Override
    public String getType() {
        return "FORMAT_DATE";
    }
}
