package com.contentagg.aggregator.dto;

import com.contentagg.aggregator.enums.SourceType;

/**
 * DTO for aggregated metrics summary.
 * Used in JPQL constructor queries.
 */
public record SourceMetricsSummary(
        String sourceId,
        SourceType sourceType,
        Long totalPosts,
        Long totalErrors,
        Double avgProcessingTimeMs
) {}
