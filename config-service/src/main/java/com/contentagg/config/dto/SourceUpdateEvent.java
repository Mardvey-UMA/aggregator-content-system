package com.contentagg.config.dto;

import com.contentagg.config.enums.SourceType;

import java.time.Instant;
import java.util.Map;

/**
 * Record representing a source configuration update event for Kafka.
 * Sent when source configuration is created, updated, or deleted.
 *
 * @param id Source identifier
 * @param eventType Type of event (CREATED, UPDATED, DELETED)
 * @param sourceType Type of the content source
 * @param name Source name
 * @param isActive Whether the source is active
 * @param timestamp Event timestamp
 */
public record SourceUpdateEvent(
        String id,
        SourceEventType eventType,
        SourceType sourceType,
        String name,
        Boolean isActive,
        Instant timestamp
) {
    public SourceUpdateEvent {
        if (timestamp == null) {
            timestamp = Instant.now();
        }
    }

    /**
     * Type of source update event
     */
    public enum SourceEventType {
        CREATED,
        UPDATED,
        DELETED
    }
}
