package com.contentagg.aggregator.dto;

import com.contentagg.aggregator.enums.SourceType;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;
import java.util.Map;

/**
 * REST API response for parser metrics.
 */
public record MetricsResponse(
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
        String lastProcessedAt,

        @JsonProperty("date")
        LocalDate date
) {}

/**
 * Aggregated metrics response by source.
 */
record SourceMetricsResponse(
        @JsonProperty("source_id")
        String sourceId,

        @JsonProperty("source_type")
        SourceType sourceType,

        @JsonProperty("total_posts")
        Long totalPosts,

        @JsonProperty("total_errors")
        Long totalErrors,

        @JsonProperty("avg_processing_time_ms")
        Double avgProcessingTimeMs,

        @JsonProperty("metrics_by_date")
        Map<LocalDate, MetricsResponse> metricsByDate
) {}
