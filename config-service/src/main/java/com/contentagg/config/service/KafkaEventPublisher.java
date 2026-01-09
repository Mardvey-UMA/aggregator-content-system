package com.contentagg.config.service;

import com.contentagg.config.dto.SourceUpdateEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

/**
 * Service for publishing source configuration update events to Kafka.
 * Uses topic name from configuration - NO HARDCODED TOPICS!
 */
@Service
public class KafkaEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaEventPublisher.class);

    private final KafkaTemplate<String, SourceUpdateEvent> kafkaTemplate;
    private final String topic;

    public KafkaEventPublisher(
            KafkaTemplate<String, SourceUpdateEvent> kafkaTemplate,
            String sourceConfigUpdatedTopic) {  // Injected from @Bean in KafkaProducerConfig
        this.kafkaTemplate = kafkaTemplate;
        this.topic = sourceConfigUpdatedTopic;
        log.info("KafkaEventPublisher initialized with topic: {}", topic);
    }

    /**
     * Publish source update event to Kafka
     *
     * @param event The event to publish
     */
    public void publishSourceEvent(SourceUpdateEvent event) {
        try {
            log.debug("Publishing source event: {} for source: {}", event.eventType(), event.id());
            kafkaTemplate.send(topic, event.id(), event);
            log.info("Successfully published source event: {} for source: {}", event.eventType(), event.id());
        } catch (Exception e) {
            log.error("Failed to publish source event for source: {}", event.id(), e);
            // Don't throw - we don't want to fail the transaction if Kafka is down
        }
    }
}
