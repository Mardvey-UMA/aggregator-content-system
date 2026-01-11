package com.contentagg.config.service;

import com.contentagg.config.db.tables.records.SourceRecord;
import com.contentagg.config.dto.SourceRequest;
import com.contentagg.config.dto.SourceResponse;
import com.contentagg.config.enums.SourceType;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Mapper for converting between SourceRecord/Source entity and DTOs.
 * Uses modern Java patterns for clean conversion.
 */
@Component
public class SourceMapper {

    private final ObjectMapper objectMapper;

    public SourceMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Convert SourceRequest to SourceRecord (jOOQ)
     */
    public SourceRecord toRecord(SourceRequest request) {
        SourceRecord record = new SourceRecord();
        record.setSourceType(request.sourceType().name());
        record.setName(request.name());
        record.setUrl(request.url());
        record.setUpdateFrequencyMinutes(request.updateFrequencyMinutes());
        record.setIsActive(request.isActive());
        record.setParameters(convertParametersToJson(request.parameters()));
        return record;
    }

    /**
     * Update SourceRecord from SourceRequest
     */
    public void updateRecord(SourceRecord record, SourceRequest request) {
        record.setSourceType(request.sourceType().name());
        record.setName(request.name());
        record.setUrl(request.url());
        record.setUpdateFrequencyMinutes(request.updateFrequencyMinutes());
        record.setIsActive(request.isActive());
        record.setParameters(convertParametersToJson(request.parameters()));
    }

    /**
     * Convert SourceRecord to SourceResponse
     */
    public SourceResponse toResponse(SourceRecord record) {
        return new SourceResponse(
                record.getId().toString(),
                SourceType.valueOf(record.getSourceType()),
                record.getName(),
                record.getUrl(),
                record.getUpdateFrequencyMinutes(),
                record.getIsActive(),
                parseParametersFromJson(record.getParameters()),
                record.getCreatedAt(),
                record.getUpdatedAt()
        );
    }

    /**
     * Convert parameters Map to JSON string for storage
     */
    private String convertParametersToJson(Map<String, Object> parameters) {
        if (parameters == null || parameters.isEmpty()) {
            return "{}";
        }
        try {
            return objectMapper.writeValueAsString(parameters);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to convert parameters to JSON", e);
        }
    }

    /**
     * Parse JSON string to parameters Map
     */
    @SuppressWarnings("unchecked")
    private Map<String, Object> parseParametersFromJson(String json) {
        if (json == null || json.isBlank() || "{}".equals(json)) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(json, Map.class);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to parse parameters from JSON", e);
        }
    }
}
