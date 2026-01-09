package com.contentagg.aggregator.api;

import com.contentagg.aggregator.domain.UnifiedContent;
import com.contentagg.aggregator.metrics.ContentMetricsService;
import com.contentagg.aggregator.repository.ContentRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * REST API for content metrics and statistics.
 */
@RestController
@RequestMapping("/api/v1/metrics")
@Tag(name = "Metrics", description = "Content aggregation metrics and statistics")
public class MetricsController {

    private final ContentMetricsService metricsService;
    private final ContentRepository contentRepository;

    public MetricsController(ContentMetricsService metricsService, ContentRepository contentRepository) {
        this.metricsService = metricsService;
        this.contentRepository = contentRepository;
    }

    @GetMapping
    @Operation(summary = "Get all metrics", description = "Returns comprehensive metrics about content aggregation")
    public ResponseEntity<Map<String, Object>> getAllMetrics() {
        Map<String, Object> metrics = metricsService.getMetricsSnapshot();
        return ResponseEntity.ok(metrics);
    }

    @GetMapping("/summary")
    @Operation(summary = "Get metrics summary", description = "Returns a brief summary of content statistics")
    public ResponseEntity<Map<String, Object>> getSummary() {
        Map<String, Object> summary = new HashMap<>();

        long total = contentRepository.countTotal();
        summary.put("totalContent", total);

        // Count by source
        var sourceCounts = contentRepository.countBySourceType();
        Map<String, Long> bySource = new HashMap<>();
        for (Object[] row : sourceCounts) {
            bySource.put((String) row[0], ((Number) row[1]).longValue());
        }
        summary.put("bySourceType", bySource);

        // Last 24 hours
        Instant oneDayAgo = Instant.now().minus(24, ChronoUnit.HOURS);
        long last24h = contentRepository.countCreatedSince(oneDayAgo);
        summary.put("contentLast24Hours", last24h);

        // Last hour
        Instant oneHourAgo = Instant.now().minus(1, ChronoUnit.HOURS);
        long lastHour = contentRepository.countCreatedSince(oneHourAgo);
        summary.put("contentLastHour", lastHour);

        return ResponseEntity.ok(summary);
    }

    @GetMapping("/by-source")
    @Operation(summary = "Get content count by source type", description = "Returns content count grouped by source type")
    public ResponseEntity<Map<String, Long>> getBySource() {
        var sourceCounts = contentRepository.countBySourceType();
        Map<String, Long> result = new HashMap<>();
        for (Object[] row : sourceCounts) {
            result.put((String) row[0], ((Number) row[1]).longValue());
        }
        return ResponseEntity.ok(result);
    }

    @GetMapping("/latest")
    @Operation(summary = "Get latest content", description = "Returns the most recently aggregated content items")
    public ResponseEntity<List<ContentSummaryDto>> getLatest(
            @Parameter(description = "Number of items to return (max 100)")
            @RequestParam(defaultValue = "10") int limit) {

        if (limit > 100) {
            limit = 100;
        }

        List<UnifiedContent> latest = contentRepository.findLatest(limit);
        List<ContentSummaryDto> result = latest.stream()
                .map(this::toSummaryDto)
                .collect(Collectors.toList());

        return ResponseEntity.ok(result);
    }

    @GetMapping("/health")
    @Operation(summary = "Get system health metrics", description = "Returns health-related metrics for monitoring")
    public ResponseEntity<Map<String, Object>> getHealthMetrics() {
        Map<String, Object> health = new HashMap<>();

        // Database connectivity
        try {
            long count = contentRepository.count();
            health.put("databaseStatus", "healthy");
            health.put("databaseRecords", count);
        } catch (Exception e) {
            health.put("databaseStatus", "unhealthy");
            health.put("databaseError", e.getMessage());
        }

        // Get processing metrics
        var snapshot = metricsService.getMetricsSnapshot();
        health.put("errorsCount", snapshot.get("errorsCount"));
        health.put("duplicatesDetected", snapshot.get("duplicatesDetected"));

        return ResponseEntity.ok(health);
    }

    private ContentSummaryDto toSummaryDto(UnifiedContent content) {
        return new ContentSummaryDto(
                content.getId().toString(),
                content.getSourceType(),
                content.getSourceId(),
                content.getTitle(),
                content.getPublishedAt(),
                content.getCreatedAt()
        );
    }

    /**
     * DTO for content summary in metrics responses.
     */
    public record ContentSummaryDto(
            String id,
            String sourceType,
            String sourceId,
            String title,
            Instant publishedAt,
            Instant createdAt
    ) {}
}
