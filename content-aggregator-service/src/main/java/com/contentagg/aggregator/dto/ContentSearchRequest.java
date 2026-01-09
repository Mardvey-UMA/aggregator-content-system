package com.contentagg.aggregator.dto;

import com.contentagg.aggregator.enums.SourceType;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

/**
 * Request DTO for content filtering and pagination.
 */
public record ContentSearchRequest(
        @JsonProperty("source_type")
        SourceType sourceType,

        @JsonProperty("source_id")
        String sourceId,

        @JsonProperty("from_date")
        Instant fromDate,

        @JsonProperty("to_date")
        Instant toDate,

        @JsonProperty("search")
        String search,

        @JsonProperty("page")
        Integer page,

        @JsonProperty("size")
        Integer size,

        @JsonProperty("sort_by")
        String sortBy,

        @JsonProperty("sort_direction")
        String sortDirection
) {
    public ContentSearchRequest {
        // Set defaults
        if (page == null || page < 0) {
            page = 0;
        }
        if (size == null || size < 1 || size > 100) {
            size = 20;
        }
        if (sortBy == null) {
            sortBy = "publishedAt";
        }
        if (sortDirection == null) {
            sortDirection = "DESC";
        }
    }
}
