package com.contentagg.parser.dto;

import com.contentagg.parser.enums.SourceType;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.Map;

/**
 * Kafka event for parsed content.
 * Published to content.parsed topic.
 * Must match the format expected by content-aggregator-service.
 */
public record ContentParsedEvent(
        @JsonProperty("content_hash")
        String contentHash,

        @JsonProperty("title")
        String title,

        @JsonProperty("description")
        String description,

        @JsonProperty("source_id")
        String sourceId,

        @JsonProperty("source_type")
        SourceType sourceType,

        @JsonProperty("url")
        String url,

        @JsonProperty("published_at")
        Instant publishedAt,

        @JsonProperty("author")
        String author,

        @JsonProperty("media")
        Map<String, Object> media,

        @JsonProperty("metadata")
        Map<String, Object> metadata,

        @JsonProperty("parsed_at")
        Instant parsedAt,

        @JsonProperty("processing_time_ms")
        Long processingTimeMs
) {
    public ContentParsedEvent {
        // Defensive copy for mutable collections
        if (media != null) {
            media = Map.copyOf(media);
        }
        if (metadata != null) {
            metadata = Map.copyOf(metadata);
        }
        // Set default for parsedAt if not provided
        if (parsedAt == null) {
            parsedAt = Instant.now();
        }
    }
}
