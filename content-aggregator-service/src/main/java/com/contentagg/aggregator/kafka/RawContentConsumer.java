package com.contentagg.aggregator.kafka;

import com.contentagg.aggregator.service.ContentProcessor;
import com.contentagg.common.api.RawContent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.support.Acknowledgment;

/**
 * Abstract base class for all Kafka consumers that process raw content.
 * Provides common message processing logic with manual acknowledgment.
 */
public abstract class RawContentConsumer {

    private static final Logger log = LoggerFactory.getLogger(RawContentConsumer.class);

    protected final ContentProcessor contentProcessor;

    protected RawContentConsumer(ContentProcessor contentProcessor) {
        this.contentProcessor = contentProcessor;
    }

    /**
     * Process a raw content message from Kafka.
     * Handles acknowledgment and error scenarios.
     *
     * @param rawContent the raw content message
     * @param ack Kafka acknowledgment handle
     */
    protected void processMessage(RawContent rawContent, Acknowledgment ack) {
        try {
            log.debug("Processing message: {} from {} (source: {})",
                    rawContent.getContentId(),
                    rawContent.getSourceType(),
                    rawContent.getSourceId());

            contentProcessor.process(rawContent);

            // Manual acknowledgment - only ack if processing succeeded
            if (ack != null) {
                ack.acknowledge();
                log.debug("Message acknowledged: {}", rawContent.getContentId());
            }

        } catch (Exception e) {
            log.error("Failed to process message: {} from {} - Error: {}",
                    rawContent.getContentId(),
                    rawContent.getSourceType(),
                    e.getMessage(),
                    e);
            // Don't acknowledge - message will be retried by Kafka
            // This ensures at-least-once delivery semantics
        }
    }
}
