package com.pwc.amp.marketplace.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.pwc.amp.marketplace.service.postprocessing.DataPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Configuration
public class AppConfig {

    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);
        return mapper;
    }

    // This bean collects all DataPostProcessor implementations
    @Bean
    public Map<String, DataPostProcessor> postProcessors(List<DataPostProcessor> processors) {
        return processors.stream()
                .collect(Collectors.toMap(DataPostProcessor::getType, Function.identity()));
    }
}
