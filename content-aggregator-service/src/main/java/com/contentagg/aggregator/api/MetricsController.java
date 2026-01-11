package com.contentagg.aggregator.api;

import com.contentagg.aggregator.db.tables.records.ParserMetricsRecord;
import com.contentagg.aggregator.enums.SourceType;
import com.contentagg.aggregator.repository.ParserMetricsRepository;
import com.contentagg.aggregator.service.ContentService;
import com.contentagg.aggregator.service.MetricsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * REST API for parser metrics.
 * Provides metrics by sources and parsers.
 */
@RestController
@RequestMapping("/api/v1/metrics")
@Tag(name = "Metrics", description = "Parser metrics API")
public class MetricsController {

    private static final Logger log = LoggerFactory.getLogger(MetricsController.class);

    private final MetricsService metricsService;
    private final ParserMetricsRepository metricsRepository;
    private final ContentService contentService;

    public MetricsController(
            MetricsService metricsService,
            ParserMetricsRepository metricsRepository,
            ContentService contentService) {
        this.metricsService = metricsService;
        this.metricsRepository = metricsRepository;
        this.contentService = contentService;
    }

    /**
     * Get all metrics summary.
     * GET /api/v1/metrics
     */
    @GetMapping
    @Operation(summary = "Get metrics summary", description = "Get overall metrics summary")
    public ResponseEntity<Map<String, Object>> getMetricsSummary() {
        Map<String, Object> summary = new HashMap<>();

        // Overall metrics
        summary.put("overall", metricsService.getMetricsSummary());

        // Content counts
        summary.put("totalContent", contentService.getTotalContentCount());

        // Content by source type
        Map<String, Long> bySourceType = new HashMap<>();
        for (SourceType type : SourceType.values()) {
            long count = contentService.getContentCountBySourceType(type);
            if (count > 0) {
                bySourceType.put(type.name(), count);
            }
        }
        summary.put("contentBySourceType", bySourceType);

        return ResponseEntity.ok(summary);
    }

    /**
     * Get metrics by source.
     * GET /api/v1/metrics/sources
     */
    @GetMapping("/sources")
    @Operation(summary = "Get metrics by source", description = "Get metrics grouped by source")
    public ResponseEntity<Map<String, Object>> getMetricsBySource(
            @Parameter(description = "Source ID filter")
            @RequestParam(required = false) String sourceId,

            @Parameter(description = "Source type filter")
            @RequestParam(required = false) SourceType sourceType) {

        Map<String, Object> result = new HashMap<>();

        if (sourceId != null) {
            // Get metrics for specific source
            List<ParserMetricsRecord> metrics = metricsRepository.findBySourceIdOrderByDateDesc(sourceId);
            result.put("sourceId", sourceId);
            result.put("metrics", metrics);

            // Calculate totals
            long totalPosts = metrics.stream().mapToLong(ParserMetricsRecord::getPostsCount).sum();
            long totalErrors = metrics.stream().mapToLong(ParserMetricsRecord::getErrorsCount).sum();
            double avgTime = metrics.stream()
                    .filter(m -> m.getAvgProcessingTimeMs() != null)
                    .mapToInt(ParserMetricsRecord::getAvgProcessingTimeMs)
                    .average()
                    .orElse(0.0);

            result.put("totalPosts", totalPosts);
            result.put("totalErrors", totalErrors);
            result.put("avgProcessingTimeMs", avgTime);

        } else if (sourceType != null) {
            // Get metrics for source type
            List<ParserMetricsRecord> metrics = metricsRepository.findBySourceTypeOrderByDateDesc(sourceType);
            result.put("sourceType", sourceType);
            result.put("metrics", metrics);

            long totalPosts = metricsRepository.getTotalPostsBySourceType(sourceType);
            long totalErrors = metricsRepository.getTotalErrorsBySourceType(sourceType);

            result.put("totalPosts", totalPosts);
            result.put("totalErrors", totalErrors);

        } else {
            // Get all metrics
            result.put("message", "Please specify sourceId or sourceType parameter");
        }

        return ResponseEntity.ok(result);
    }

    /**
     * Get parser metrics.
     * GET /api/v1/metrics/parsers
     */
    @GetMapping("/parsers")
    @Operation(summary = "Get parser metrics", description = "Get parser performance metrics")
    public ResponseEntity<Map<String, Object>> getParserMetricsRecord(
            @Parameter(description = "Source ID")
            @RequestParam(required = false) String sourceId,

            @Parameter(description = "Source type")
            @RequestParam(required = false) SourceType sourceType,

            @Parameter(description = "Date (ISO format)")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        Map<String, Object> result = new HashMap<>();

        List<ParserMetricsRecord> metrics;

        if (sourceId != null) {
            if (date != null) {
                // Specific source and date
                ParserMetricsRecord metric = metricsRepository.findBySourceIdAndDate(sourceId, date).orElse(null);
                result.put("metrics", metric != null ? List.of(metric) : List.of());
            } else {
                // All dates for source
                metrics = metricsRepository.findBySourceIdOrderByDateDesc(sourceId);
                result.put("metrics", metrics);
            }
        } else if (sourceType != null) {
            metrics = metricsRepository.findBySourceTypeOrderByDateDesc(sourceType);
            result.put("metrics", metrics);
        } else if (date != null) {
            metrics = metricsRepository.findByDate(date);
            result.put("metrics", metrics);
        } else {
            result.put("message", "Please specify sourceId, sourceType, or date parameter");
            return ResponseEntity.ok(result);
        }

        return ResponseEntity.ok(result);
    }

    /**
     * Get health metrics.
     * GET /api/v1/metrics/health
     */
    @GetMapping("/health")
    @Operation(summary = "Get health metrics", description = "Get system health and performance metrics")
    public ResponseEntity<Map<String, Object>> getHealthMetrics() {
        Map<String, Object> health = new HashMap<>();

        // Database status
        try {
            long count = contentService.getTotalContentCount();
            health.put("databaseStatus", "healthy");
            health.put("totalContentInDb", count);
        } catch (Exception e) {
            health.put("databaseStatus", "unhealthy");
            health.put("databaseError", e.getMessage());
        }

        // Processing metrics
        var metricsSummary = metricsService.getMetricsSummary();
        health.put("totalPostsProcessed", metricsSummary.get("totalPosts"));
        health.put("totalErrors", metricsSummary.get("totalErrors"));
        health.put("duplicatesDetected", metricsSummary.get("duplicatesDetected"));

        return ResponseEntity.ok(health);
    }
}
