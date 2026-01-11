package com.contentagg.aggregator.service;

import com.contentagg.aggregator.domain.UnifiedContent;
import com.contentagg.aggregator.metrics.ContentMetricsService;
import com.contentagg.aggregator.repository.ContentRepository;
import com.contentagg.common.api.Media;
import com.contentagg.common.api.RawContent;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Processes raw content from Kafka topics.
 * Handles deduplication, storage, and publishing to unified topic.
 */
@Service
public class ContentProcessor {

    private static final Logger log = LoggerFactory.getLogger(ContentProcessor.class);

    private final ContentRepository contentRepository;
    private final UnifiedContentPublisher unifiedPublisher;
    private final ContentMetricsService metricsService;

    public ContentProcessor(
            ContentRepository contentRepository,
            UnifiedContentPublisher unifiedPublisher,
            ContentMetricsService metricsService) {
        this.contentRepository = contentRepository;
        this.unifiedPublisher = unifiedPublisher;
        this.metricsService = metricsService;
    }

    /**
     * Process raw content from Kafka message.
     * Checks for duplicates, stores new content, and publishes to unified topic.
     *
     * @param rawContent the raw content message from Kafka
     */
    @Transactional
    public void process(RawContent rawContent) {
        Timer.Sample timerSample = Timer.start();

        String contentHash = rawContent.getContentHash();

        log.debug("Processing content: {} from {} (hash: {})",
                rawContent.getContentId(),
                rawContent.getSourceType(),
                contentHash);

        // Check if already exists (deduplication)
        if (contentRepository.existsByContentHash(contentHash)) {
            log.debug("Content already exists (duplicate), skipping: hash={}", contentHash);
            metricsService.recordDuplicate();
            timerSample.stop(metricsService.getProcessingTimer());
            return;
        }

        try {
            // Create entity from raw content
            UnifiedContent content = mapToEntity(rawContent);

            // Save to database
            UnifiedContent saved = contentRepository.save(content);

            log.info("Stored new content: id={}, hash={}, source={}:{}",
                    saved.getId(),
                    contentHash,
                    saved.getSourceType(),
                    saved.getSourceId());

            // Record metrics
            metricsService.recordProcessed(saved.getSourceType());

            // Publish to unified topic
            unifiedPublisher.publish(saved);
            metricsService.recordPublished();

            timerSample.stop(metricsService.getProcessingTimer());

        } catch (DataIntegrityViolationException e) {
            // Race condition - another thread/consumer inserted it first
            log.warn("Duplicate detected during insert (race condition): hash={}", contentHash);
            metricsService.recordDuplicate();
            timerSample.stop(metricsService.getProcessingTimer());
            // This is expected in concurrent environments, not an error
        } catch (Exception e) {
            log.error("Failed to store content: hash={}, error={}",
                    contentHash,
                    e.getMessage(),
                    e);
            metricsService.recordError();
            timerSample.stop(metricsService.getProcessingTimer());
            throw e; // Re-throw to trigger Kafka retry
        }
    }

    /**
     * Map RawContent Protobuf message to UnifiedContent entity.
     *
     * @param rawContent the source Protobuf message
     * @return mapped entity ready for persistence
     */
    private UnifiedContent mapToEntity(RawContent rawContent) {
        UnifiedContent content = new UnifiedContent();

        // Basic fields
        content.setContentHash(rawContent.getContentHash());
        content.setSourceType(rawContent.getSourceType());
        content.setSourceId(rawContent.getSourceId());
        content.setPublishedAt(Instant.ofEpochSecond(rawContent.getPublishedAt()));
        content.setTitle(rawContent.getTitle());
        content.setContent(rawContent.getText());

        // Convert media from Protobuf list to JSONB map
        Map<String, Object> mediaMap = convertMediaToMap(rawContent.getMediaList());
        content.setMedia(mediaMap);

        // Metadata (store raw_data and other fields)
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("raw_data", rawContent.getRawData());
        metadata.put("content_id", rawContent.getContentId());
        content.setMetadata(metadata);

        return content;
    }

    /**
     * Convert Protobuf Media list to JSONB-compatible Map structure.
     *
     * @param mediaList Protobuf media list
     * @return Map representation for JSONB storage
     */
    private Map<String, Object> convertMediaToMap(List<Media> mediaList) {
        if (mediaList == null || mediaList.isEmpty()) {
            return null;
        }

        Map<String, Object> mediaMap = new HashMap<>();

        // Convert each media item to a map
        List<Map<String, Object>> mediaItems = mediaList.stream()
                .map(media -> {
                    Map<String, Object> item = new HashMap<>();
                    item.put("media_id", media.getMediaId());
                    item.put("media_type", media.getMediaType());
                    item.put("minio_path", media.getMinioPath());
                    item.put("size_bytes", media.getSizeBytes());
                    return item;
                })
                .collect(Collectors.toList());

        mediaMap.put("items", mediaItems);
        mediaMap.put("count", mediaItems.size());

        return mediaMap;
    }
}
