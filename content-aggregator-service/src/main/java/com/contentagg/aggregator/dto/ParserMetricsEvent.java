package com.contentagg.aggregator.dto;

import com.contentagg.aggregator.enums.SourceType;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

/**
 * Kafka event for parser metrics.
 * Produced to metrics.parser topic.
 */
public record ParserMetricsEvent(
        @JsonProperty("source_id")
        String sourceId,

        @JsonProperty("source_type")
        SourceType sourceType,

        @JsonProperty("posts_count")
        Integer postsCount,

        @JsonProperty("errors_count")
        Integer errorsCount,

        @JsonProperty("avg_processing_time_ms")
        Integer avgProcessingTimeMs,

        @JsonProperty("last_processed_at")
        Instant lastProcessedAt,

        @JsonProperty("date")
        String date,

        @JsonProperty("timestamp")
        Instant timestamp
) {
    public ParserMetricsEvent {
        // Convert null lastProcessedAt to empty string for JSON serialization
        if (lastProcessedAt == null) {
            lastProcessedAt = Instant.EPOCH; // Default value for null
        }
    }
}
