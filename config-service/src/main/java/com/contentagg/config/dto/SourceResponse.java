package com.contentagg.config.dto;

import com.contentagg.config.enums.SourceType;

import java.time.Instant;
import java.util.Map;

/**
 * Record for source configuration response.
 * Uses Java 25+ Record feature for immutable data carrier.
 *
 * @param id Unique identifier
 * @param sourceType Type of the content source
 * @param name Human-readable name
 * @param url URL of the source
 * @param updateFrequencyMinutes How often to fetch updates (in minutes)
 * @param isActive Whether the source is currently active
 * @param parameters Source-specific configuration parameters
 * @param createdAt Timestamp when created
 * @param updatedAt Timestamp when last updated
 */
public record SourceResponse(
        String id,
        SourceType sourceType,
        String name,
        String url,
        Integer updateFrequencyMinutes,
        Boolean isActive,
        Map<String, Object> parameters,
        Instant createdAt,
        Instant updatedAt
) {
    // Defensive copy constructor
    public SourceResponse {
        if (parameters != null) {
            parameters = Map.copyOf(parameters);
        }
    }
}
