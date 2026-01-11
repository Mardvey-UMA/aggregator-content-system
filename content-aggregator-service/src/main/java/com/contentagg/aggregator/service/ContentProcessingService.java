package com.contentagg.aggregator.service;

import com.contentagg.aggregator.db.tables.AggregatedContent;
import com.contentagg.aggregator.db.tables.records.AggregatedContentRecord;
import com.contentagg.aggregator.dto.ContentParsedEvent;
import com.contentagg.aggregator.enums.SourceType;
import com.contentagg.aggregator.repository.AggregatedContentRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.Timer;
import org.jooq.DSLContext;
import org.jooq.JSONB;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Service for processing parsed content from Kafka.
 * Consumes from content.parsed topic, stores in database, tracks metrics.
 */
@Service
public class ContentProcessingService {

    private static final Logger log = LoggerFactory.getLogger(ContentProcessingService.class);

    private final AggregatedContentRepository contentRepository;
    private final MetricsService metricsService;
    private final ObjectMapper objectMapper;
    private final DSLContext dsl;

    public ContentProcessingService(
            AggregatedContentRepository contentRepository,
            MetricsService metricsService,
            ObjectMapper objectMapper,
            DSLContext dsl) {
        this.contentRepository = contentRepository;
        this.metricsService = metricsService;
        this.objectMapper = objectMapper;
        this.dsl = dsl;
    }

    /**
     * Listen for parsed content from parsers.
     * Consumes from: kafka.topics.content-parsed (content.parsed)
     */
    @KafkaListener(
            topics = "#{@contentParsedTopic}",
            groupId = "#{@kafkaConsumerConfig.groupId}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    @Transactional
    public void processParsedContent(
            @Payload ContentParsedEvent event,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            @Header(KafkaHeaders.OFFSET) long offset,
            Acknowledgment acknowledgment) {

        Timer.Sample timer = Timer.start();

        try {
            log.debug("Processing content from source: {}:{} (hash: {})",
                    event.sourceType(), event.sourceId(), event.contentHash());

            // Check for duplicates
            if (contentRepository.existsByContentHash(event.contentHash())) {
                log.debug("Duplicate content detected, skipping: hash={}", event.contentHash());
                metricsService.recordDuplicate(event.sourceType());
                acknowledgment.acknowledge();
                timer.stop(metricsService.getProcessingTimer());
                return;
            }

            // Map event to record
            AggregatedContentRecord content = mapToRecord(event);

            // Save to database
            AggregatedContentRecord saved = contentRepository.save(content);

            log.info("Saved aggregated content: id={}, source={}:{}, hash={}",
                    saved.getId(),
                    saved.getSourceType(),
                    saved.getSourceId(),
                    saved.getContentHash());

            // Record metrics
            metricsService.recordContentProcessed(
                    event.sourceId(),
                    event.sourceType(),
                    event.processingTimeMs()
            );

            // Acknowledge message
            acknowledgment.acknowledge();

            timer.stop(metricsService.getProcessingTimer());

        } catch (DataIntegrityViolationException e) {
            // Race condition - another consumer inserted it first
            log.warn("Duplicate detected (race condition): hash={}", event.contentHash());
            metricsService.recordDuplicate(event.sourceType());
            acknowledgment.acknowledge(); // Acknowledge to avoid retry
            timer.stop(metricsService.getProcessingTimer());

        } catch (Exception e) {
            log.error("Failed to process content: hash={}, error={}",
                    event.contentHash(), e.getMessage(), e);
            metricsService.recordError(event.sourceType());
            timer.stop(metricsService.getProcessingTimer());
            // Don't acknowledge - will trigger Kafka retry
            throw e;
        }
    }

    /**
     * Map ContentParsedEvent to AggregatedContentRecord (jOOQ).
     */
    private AggregatedContentRecord mapToRecord(ContentParsedEvent event) {
        AggregatedContentRecord record = dsl.newRecord(AggregatedContent.AGGREGATED_CONTENT);
        record.setContentHash(event.contentHash());
        record.setTitle(event.title());
        record.setDescription(event.description());
        record.setSourceId(event.sourceId());
        record.setSourceType(event.sourceType().name());
        record.setUrl(event.url());
        record.setPublishedAt(toLocalDateTime(event.publishedAt()));
        record.setAuthor(event.author());

        // Convert media and metadata to JSONB
        try {
            if (event.media() != null && !event.media().isEmpty()) {
                record.setMedia(JSONB.valueOf(objectMapper.writeValueAsString(event.media())));
            }
            if (event.metadata() != null && !event.metadata().isEmpty()) {
                record.setMetadata(JSONB.valueOf(objectMapper.writeValueAsString(event.metadata())));
            }
        } catch (Exception e) {
            log.error("Failed to serialize media/metadata to JSON: {}", e.getMessage());
        }

        return record;
    }

    /**
     * Convert Instant to LocalDateTime.
     */
    private LocalDateTime toLocalDateTime(Instant instant) {
        if (instant == null) {
            return null;
        }
        return LocalDateTime.ofInstant(instant, ZoneId.systemDefault());
    }
}
