package com.contentagg.aggregator.service;

import com.contentagg.aggregator.db.tables.ParserMetrics;
import com.contentagg.aggregator.db.tables.records.ParserMetricsRecord;
import com.contentagg.aggregator.dto.ParserMetricsEvent;
import com.contentagg.aggregator.enums.SourceType;
import com.contentagg.aggregator.repository.ParserMetricsRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.jooq.DSLContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.PostConstruct;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Service for collecting, storing, and publishing parser metrics.
 * Tracks posts, errors, processing times per source.
 * Publishes to metrics.parser topic.
 */
@Service
public class MetricsService {

    private static final Logger log = LoggerFactory.getLogger(MetricsService.class);

    private final ParserMetricsRepository metricsRepository;
    private final KafkaTemplate<String, ParserMetricsEvent> kafkaTemplate;
    private final String metricsParserTopic;
    private final MeterRegistry meterRegistry;
    private final DSLContext dsl;

    // In-memory counters for real-time tracking
    private final Map<String, AtomicLong> postsCountBySource = new ConcurrentHashMap<>();
    private final Map<String, AtomicLong> errorsCountBySource = new ConcurrentHashMap<>();
    private final AtomicLong totalPosts = new AtomicLong(0);
    private final AtomicLong totalErrors = new AtomicLong(0);
    private final AtomicLong duplicatesDetected = new AtomicLong(0);

    // Micrometer metrics
    private Counter postsCounter;
    private Counter errorsCounter;
    private Counter duplicatesCounter;
    private Timer processingTimer;

    public MetricsService(
            ParserMetricsRepository metricsRepository,
            KafkaTemplate<String, ParserMetricsEvent> kafkaTemplate,
            String metricsParserTopic,
            MeterRegistry meterRegistry,
            DSLContext dsl) {
        this.metricsRepository = metricsRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.metricsParserTopic = metricsParserTopic;
        this.meterRegistry = meterRegistry;
        this.dsl = dsl;
    }

    @PostConstruct
    public void init() {
        // Register Prometheus metrics
        Gauge.builder("content.posts.total", totalPosts, AtomicLong::get)
                .description("Total posts processed")
                .register(meterRegistry);

        Gauge.builder("content.errors.total", totalErrors, AtomicLong::get)
                .description("Total processing errors")
                .register(meterRegistry);

        Gauge.builder("content.duplicates.total", duplicatesDetected, AtomicLong::get)
                .description("Total duplicates detected")
                .register(meterRegistry);

        postsCounter = Counter.builder("content.processed")
                .description("Content items processed")
                .register(meterRegistry);

        errorsCounter = Counter.builder("content.errors")
                .description("Content processing errors")
                .register(meterRegistry);

        duplicatesCounter = Counter.builder("content.duplicates")
                .description("Duplicate content items")
                .register(meterRegistry);

        processingTimer = Timer.builder("content.processing.time")
                .description("Content processing time")
                .register(meterRegistry);

        log.info("Metrics service initialized");
    }

    /**
     * Record processed content event.
     */
    @Transactional
    public void recordContentProcessed(String sourceId, SourceType sourceType, Long processingTimeMs) {
        postsCounter.increment();
        totalPosts.incrementAndGet();

        String key = sourceId + ":" + sourceType;
        postsCountBySource.computeIfAbsent(key, k -> {
            AtomicLong counter = new AtomicLong(0);
            Gauge.builder("content.posts.by_source", counter, AtomicLong::get)
                    .tag("source_id", sourceId)
                    .tag("source_type", sourceType.name())
                    .description("Posts count by source")
                    .register(meterRegistry);
            return counter;
        }).incrementAndGet();

        // Update daily metrics in database
        updateDailyMetrics(sourceId, sourceType, processingTimeMs, true);

        // Publish metrics event to Kafka
        publishMetricsEvent(sourceId, sourceType);
    }

    /**
     * Record duplicate content detection.
     */
    public void recordDuplicate(SourceType sourceType) {
        duplicatesCounter.increment();
        duplicatesDetected.incrementAndGet();
        log.debug("Duplicate recorded for source type: {}", sourceType);
    }

    /**
     * Record processing error.
     */
    @Transactional
    public void recordError(SourceType sourceType) {
        errorsCounter.increment();
        totalErrors.incrementAndGet();

        // Update database metrics (without specific source ID)
        updateDailyMetrics("_unknown", sourceType, null, false);
    }

    /**
     * Update daily metrics in database.
     */
    private void updateDailyMetrics(String sourceId, SourceType sourceType, Long processingTimeMs, boolean isSuccess) {
        LocalDate today = LocalDate.now();

        ParserMetricsRecord metrics = metricsRepository
                .findBySourceIdAndDate(sourceId, today)
                .orElseGet(() -> {
                    ParserMetricsRecord newRecord = dsl.newRecord(ParserMetrics.PARSER_METRICS);
                    newRecord.setSourceId(sourceId);
                    newRecord.setSourceType(sourceType.name());
                    newRecord.setDate(today);
                    newRecord.setPostsCount(0);
                    newRecord.setErrorsCount(0);
                    newRecord.setCreatedAt(java.time.LocalDateTime.now());
                    return newRecord;
                });

        if (isSuccess) {
            metrics.setPostsCount(metrics.getPostsCount() + 1);
            metrics.setLastProcessedAt(LocalDateTime.now());

            if (processingTimeMs != null) {
                // Update average processing time
                int currentAvg = metrics.getAvgProcessingTimeMs() != null ? metrics.getAvgProcessingTimeMs() : 0;
                int newAvg = (currentAvg + processingTimeMs.intValue()) / 2;
                metrics.setAvgProcessingTimeMs(newAvg);
            }
        } else {
            metrics.setErrorsCount(metrics.getErrorsCount() + 1);
        }

        metricsRepository.save(metrics);
    }

    /**
     * Publish metrics event to Kafka.
     */
    private void publishMetricsEvent(String sourceId, SourceType sourceType) {
        try {
            LocalDate today = LocalDate.now();
            ParserMetricsRecord metrics = metricsRepository.findBySourceIdAndDate(sourceId, today).orElse(null);

            if (metrics != null) {
                Instant lastProcessedAt = null;
                if (metrics.getLastProcessedAt() != null) {
                    lastProcessedAt = metrics.getLastProcessedAt().atZone(ZoneId.systemDefault()).toInstant();
                }

                ParserMetricsEvent event = new ParserMetricsEvent(
                        metrics.getSourceId(),
                        SourceType.valueOf(metrics.getSourceType()),
                        metrics.getPostsCount(),
                        metrics.getErrorsCount(),
                        metrics.getAvgProcessingTimeMs(),
                        lastProcessedAt,
                        metrics.getDate().toString(),
                        Instant.now()
                );

                kafkaTemplate.send(metricsParserTopic, sourceId, event);
                log.debug("Published metrics event for source: {}", sourceId);
            }
        } catch (Exception e) {
            log.error("Failed to publish metrics event: source={}, error={}", sourceId, e.getMessage());
        }
    }

    /**
     * Get timer for measuring processing duration.
     */
    public Timer getProcessingTimer() {
        return processingTimer;
    }

    /**
     * Get metrics summary for API.
     */
    public Map<String, Object> getMetricsSummary() {
        Map<String, Object> summary = new java.util.HashMap<>();
        summary.put("totalPosts", totalPosts.get());
        summary.put("totalErrors", totalErrors.get());
        summary.put("duplicatesDetected", duplicatesDetected.get());

        // Posts by source
        Map<String, Long> postsBySource = new java.util.HashMap<>();
        postsCountBySource.forEach((k, v) -> postsBySource.put(k, v.get()));
        summary.put("postsBySource", postsBySource);

        return summary;
    }

    /**
     * Scheduled task to refresh metrics from database.
     */
    @Scheduled(fixedRate = 60000) // Every minute
    public void refreshMetrics() {
        try {
            // Could sync with DB if needed
            log.debug("Metrics refreshed");
        } catch (Exception e) {
            log.error("Failed to refresh metrics: {}", e.getMessage());
        }
    }
}
