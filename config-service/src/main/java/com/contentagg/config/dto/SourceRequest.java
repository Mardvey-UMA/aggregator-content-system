package com.contentagg.config.dto;

import com.contentagg.config.enums.SourceType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.Map;

/**
 * Record for creating/updating a source configuration.
 * Uses Java 25+ Record feature with validation.
 *
 * @param sourceType Type of the content source
 * @param name Human-readable name
 * @param url Optional URL of the source
 * @param updateFrequencyMinutes How often to fetch updates (in minutes)
 * @param isActive Whether the source is currently active
 * @param parameters Source-specific configuration parameters
 */
public record SourceRequest(
        @NotNull(message = "Source type is required")
        SourceType sourceType,

        @NotBlank(message = "Name is required")
        String name,

        String url,

        @Min(value = 1, message = "Update frequency must be at least 1 minute")
        Integer updateFrequencyMinutes,

        @NotNull(message = "Active status is required")
        Boolean isActive,

        @NotNull(message = "Parameters are required")
        Map<String, Object> parameters
) {
    public SourceRequest {
        // Defensive copy for mutable parameters
        if (parameters != null) {
            parameters = Map.copyOf(parameters);
        }
        // Set default frequency if not provided
        if (updateFrequencyMinutes == null) {
            updateFrequencyMinutes = 60;
        }
    }
}
