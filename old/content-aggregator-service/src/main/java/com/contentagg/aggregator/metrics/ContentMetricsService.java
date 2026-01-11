package com.contentagg.aggregator.metrics;

import com.contentagg.aggregator.repository.ContentRepository;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Service for tracking and exposing content metrics.
 * Provides Prometheus-compatible metrics for monitoring.
 */
@Service
public class ContentMetricsService {

    private static final Logger log = LoggerFactory.getLogger(ContentMetricsService.class);

    private final ContentRepository contentRepository;
    private final MeterRegistry meterRegistry;

    // Atomic counters for real-time tracking
    private final AtomicLong totalContentCount = new AtomicLong(0);
    private final AtomicLong contentPublishedCount = new AtomicLong(0);
    private final AtomicLong duplicatesCount = new AtomicLong(0);
    private final AtomicLong errorsCount = new AtomicLong(0);
    private final Map<String, AtomicLong> contentBySourceType = new ConcurrentHashMap<>();

    // Micrometer counters
    private Counter contentProcessedCounter;
    private Counter contentPublishedCounter;
    private Counter duplicatesCounter;
    private Counter errorsCounter;
    private Timer processingTimer;

    public ContentMetricsService(ContentRepository contentRepository, MeterRegistry meterRegistry) {
        this.contentRepository = contentRepository;
        this.meterRegistry = meterRegistry;
    }

    @PostConstruct
    public void init() {
        // Register gauges for current counts
        Gauge.builder("content.total", totalContentCount, AtomicLong::get)
                .description("Total content in database")
                .register(meterRegistry);

        Gauge.builder("content.published.total", contentPublishedCount, AtomicLong::get)
                .description("Total content published to Kafka")
                .register(meterRegistry);

        Gauge.builder("content.duplicates.total", duplicatesCount, AtomicLong::get)
                .description("Total duplicates detected")
                .register(meterRegistry);

        // Register counters for incremental tracking
        contentProcessedCounter = Counter.builder("content.processed")
                .description("Content items processed")
                .register(meterRegistry);

        contentPublishedCounter = Counter.builder("content.published")
                .description("Content items published to Kafka")
                .register(meterRegistry);

        duplicatesCounter = Counter.builder("content.duplicates")
                .description("Duplicate content items skipped")
                .register(meterRegistry);

        errorsCounter = Counter.builder("content.errors")
                .description("Content processing errors")
                .register(meterRegistry);

        processingTimer = Timer.builder("content.processing.time")
                .description("Content processing time")
                .register(meterRegistry);

        // Initialize counts from database
        refreshCounts();
    }

    /**
     * Record content processed event.
     */
    public void recordProcessed(String sourceType) {
        contentProcessedCounter.increment();
        totalContentCount.incrementAndGet();
        contentBySourceType.computeIfAbsent(sourceType, k -> {
            AtomicLong counter = new AtomicLong(0);
            Gauge.builder("content.by_source", counter, AtomicLong::get)
                    .tag("source_type", sourceType)
                    .description("Content count by source type")
                    .register(meterRegistry);
            return counter;
        }).incrementAndGet();
    }

    /**
     * Record content published to Kafka event.
     */
    public void recordPublished() {
        contentPublishedCounter.increment();
        contentPublishedCount.incrementAndGet();
    }

    /**
     * Record duplicate content detection.
     */
    public void recordDuplicate() {
        duplicatesCounter.increment();
        duplicatesCount.incrementAndGet();
    }

    /**
     * Record processing error.
     */
    public void recordError() {
        errorsCounter.increment();
        errorsCount.incrementAndGet();
    }

    /**
     * Get timer for measuring processing duration.
     */
    public Timer getProcessingTimer() {
        return processingTimer;
    }

    /**
     * Get current metrics snapshot.
     */
    public Map<String, Object> getMetricsSnapshot() {
        Map<String, Object> metrics = new HashMap<>();
        metrics.put("totalContent", totalContentCount.get());
        metrics.put("contentPublished", contentPublishedCount.get());
        metrics.put("duplicatesDetected", duplicatesCount.get());
        metrics.put("errorsCount", errorsCount.get());

        // Content by source type
        Map<String, Long> bySource = new HashMap<>();
        contentBySourceType.forEach((k, v) -> bySource.put(k, v.get()));
        metrics.put("contentBySourceType", bySource);

        // Last hour stats
        try {
            Instant oneHourAgo = Instant.now().minus(1, ChronoUnit.HOURS);
            long lastHourCount = contentRepository.countCreatedSince(oneHourAgo);
            metrics.put("contentLastHour", lastHourCount);
        } catch (Exception e) {
            log.warn("Failed to get last hour count: {}", e.getMessage());
        }

        return metrics;
    }

    /**
     * Refresh counts from database.
     * Called periodically to sync with actual database state.
     */
    @Scheduled(fixedRate = 60000) // Every minute
    public void refreshCounts() {
        try {
            // Get total count
            long total = contentRepository.countTotal();
            totalContentCount.set(total);

            // Get counts by source type
            var sourceCounts = contentRepository.countBySourceType();
            for (Object[] row : sourceCounts) {
                String sourceType = (String) row[0];
                Long count = ((Number) row[1]).longValue();

                contentBySourceType.computeIfAbsent(sourceType, k -> {
                    AtomicLong counter = new AtomicLong(0);
                    Gauge.builder("content.by_source", counter, AtomicLong::get)
                            .tag("source_type", sourceType)
                            .description("Content count by source type")
                            .register(meterRegistry);
                    return counter;
                }).set(count);
            }

            log.debug("Refreshed content metrics: total={}", total);
        } catch (Exception e) {
            log.error("Failed to refresh metrics: {}", e.getMessage(), e);
        }
    }
}
