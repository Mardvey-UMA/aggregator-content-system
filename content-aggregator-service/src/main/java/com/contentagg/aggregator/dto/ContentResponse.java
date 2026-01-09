package com.contentagg.aggregator.dto;

import com.contentagg.aggregator.enums.SourceType;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.Map;

/**
 * REST API response for aggregated content.
 */
public record ContentResponse(
        @JsonProperty("id")
        String id,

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

        @JsonProperty("created_at")
        Instant createdAt,

        @JsonProperty("updated_at")
        Instant updatedAt
) {
    public ContentResponse {
        if (media != null) {
            media = Map.copyOf(media);
        }
        if (metadata != null) {
            metadata = Map.copyOf(metadata);
        }
    }
}
