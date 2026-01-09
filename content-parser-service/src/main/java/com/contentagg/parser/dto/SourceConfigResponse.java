package com.contentagg.parser.dto;

import com.contentagg.parser.enums.SourceType;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.Map;

/**
 * DTO representing source configuration from config-service.
 * Matches the SourceResponse from config-service.
 */
public record SourceConfigResponse(
        @JsonProperty("id")
        String id,

        @JsonProperty("sourceType")
        SourceType sourceType,

        @JsonProperty("name")
        String name,

        @JsonProperty("url")
        String url,

        @JsonProperty("updateFrequencyMinutes")
        Integer updateFrequencyMinutes,

        @JsonProperty("isActive")
        Boolean isActive,

        @JsonProperty("parameters")
        Map<String, Object> parameters,

        @JsonProperty("createdAt")
        Instant createdAt,

        @JsonProperty("updatedAt")
        Instant updatedAt
) {
    public SourceConfigResponse {
        // Defensive copy for mutable collections
        if (parameters != null) {
            parameters = Map.copyOf(parameters);
        }
    }

    /**
     * Get parameter value by key with default.
     */
    public String getParameter(String key, String defaultValue) {
        if (parameters == null) {
            return defaultValue;
        }
        Object value = parameters.get(key);
        return value != null ? value.toString() : defaultValue;
    }

    /**
     * Get parameter value by key (returns null if not found).
     */
    public String getParameter(String key) {
        return getParameter(key, null);
    }

    /**
     * Get integer parameter value.
     */
    public Integer getIntParameter(String key, Integer defaultValue) {
        if (parameters == null) {
            return defaultValue;
        }
        Object value = parameters.get(key);
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        return defaultValue;
    }
}
