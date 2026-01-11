package com.contentagg.config.service;

import com.contentagg.config.db.tables.records.SourcesRecord;
import com.contentagg.config.db.tables.Sources;
import com.contentagg.config.dto.SourceRequest;
import com.contentagg.config.dto.SourceResponse;
import com.contentagg.config.enums.SourceType;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.jooq.DSLContext;
import org.jooq.JSONB;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;

/**
 * Mapper for converting between SourcesRecord/Source entity and DTOs.
 * Uses modern Java patterns for clean conversion.
 */
@Component
public class SourceMapper {

    private final ObjectMapper objectMapper;
    private final DSLContext dsl;

    public SourceMapper(ObjectMapper objectMapper, DSLContext dsl) {
        this.objectMapper = objectMapper;
        this.dsl = dsl;
    }

    /**
     * Convert SourceRequest to SourcesRecord (jOOQ)
     */
    public SourcesRecord toRecord(SourceRequest request) {
        SourcesRecord record = dsl.newRecord(Sources.SOURCES);
        record.setSourceType(request.sourceType().name());
        record.setName(request.name());
        record.setUrl(request.url());
        record.setUpdateFrequencyMinutes(request.updateFrequencyMinutes());
        record.setIsActive(request.isActive());
        record.setParameters(convertParametersToJson(request.parameters()));
        return record;
    }

    /**
     * Update SourcesRecord from SourceRequest
     */
    public void updateRecord(SourcesRecord record, SourceRequest request) {
        record.setSourceType(request.sourceType().name());
        record.setName(request.name());
        record.setUrl(request.url());
        record.setUpdateFrequencyMinutes(request.updateFrequencyMinutes());
        record.setIsActive(request.isActive());
        record.setParameters(convertParametersToJson(request.parameters()));
    }

    /**
     * Convert SourcesRecord to SourceResponse
     */
    public SourceResponse toResponse(SourcesRecord record) {
        return new SourceResponse(
                record.getId().toString(),
                SourceType.valueOf(record.getSourceType()),
                record.getName(),
                record.getUrl(),
                record.getUpdateFrequencyMinutes(),
                record.getIsActive(),
                parseParametersFromJson(record.getParameters()),
                toInstant(record.getCreatedAt()),
                toInstant(record.getUpdatedAt())
        );
    }

    /**
     * Convert LocalDateTime to Instant
     */
    private Instant toInstant(LocalDateTime localDateTime) {
        if (localDateTime == null) {
            return null;
        }
        return localDateTime.atZone(ZoneId.systemDefault()).toInstant();
    }

    /**
     * Convert parameters Map to JSONB for storage
     */
    private JSONB convertParametersToJson(Map<String, Object> parameters) {
        if (parameters == null || parameters.isEmpty()) {
            return JSONB.valueOf("{}");
        }
        try {
            return JSONB.valueOf(objectMapper.writeValueAsString(parameters));
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to convert parameters to JSON", e);
        }
    }

    /**
     * Parse JSONB to parameters Map
     */
    @SuppressWarnings("unchecked")
    private Map<String, Object> parseParametersFromJson(JSONB jsonb) {
        if (jsonb == null) {
            return Map.of();
        }
        String json = jsonb.data();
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
