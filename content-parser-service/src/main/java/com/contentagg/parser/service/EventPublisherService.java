package com.contentagg.parser.service;

import com.contentagg.parser.exception.KafkaPublishException;
import com.contentagg.parser.proto.ContentParsedEvent;
import com.contentagg.parser.proto.ParsingErrorEvent;
import com.contentagg.parser.proto.ParsingStatsEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Service for publishing events to Kafka topics
 */
@Service
public class EventPublisherService {

    private static final Logger log = LoggerFactory.getLogger(EventPublisherService.class);

    private final KafkaTemplate<String, byte[]> kafkaTemplate;
    private final String contentParsedTopic;
    private final String parsingErrorTopic;
    private final String parsingStatsTopic;

    /**
     * Constructor for dependency injection
     */
    public EventPublisherService(
            KafkaTemplate<String, byte[]> kafkaTemplate,
            @Qualifier("contentParsedTopicName") String contentParsedTopic,
            @Qualifier("parsingErrorTopicName") String parsingErrorTopic,
            @Qualifier("parsingStatsTopicName") String parsingStatsTopic) {
        this.kafkaTemplate = kafkaTemplate;
        this.contentParsedTopic = contentParsedTopic;
        this.parsingErrorTopic = parsingErrorTopic;
        this.parsingStatsTopic = parsingStatsTopic;
    }

    /**
     * Публикация события: контент спарсен
     */
    public CompletableFuture<Void> publishContentParsed(ContentParsedEvent event) {
        return publishEvent(event.toByteArray(), contentParsedTopic, "ContentParsedEvent", event.getContentId());
    }

    /**
     * Публикация события: ошибка парсинга
     */
    public CompletableFuture<Void> publishParsingError(ParsingErrorEvent event) {
        String eventId = UUID.randomUUID().toString();
        return publishEvent(event.toByteArray(), parsingErrorTopic, "ParsingErrorEvent", eventId);
    }

    /**
     * Публикация события: статистика парсинга
     */
    public CompletableFuture<Void> publishParsingStats(ParsingStatsEvent event) {
        String eventId = UUID.randomUUID().toString();
        return publishEvent(event.toByteArray(), parsingStatsTopic, "ParsingStatsEvent", eventId);
    }

    /**
     * Общий метод публикации события
     */
    private CompletableFuture<Void> publishEvent(byte[] eventBytes, String topic, String eventType, String key) {
        try {
            Message<byte[]> message = MessageBuilder
                .withPayload(eventBytes)
                .setHeader(KafkaHeaders.TOPIC, topic)
                .setHeader(KafkaHeaders.KEY, key)
                .setHeader("event_type", eventType)
                .setHeader("timestamp", System.currentTimeMillis())
                .build();

            CompletableFuture<Void> future = new CompletableFuture<>();

            kafkaTemplate.send(message)
                .whenComplete((result, exception) -> {
                    if (exception != null) {
                        log.error("Failed to publish {} to topic {}: {}",
                            eventType, topic, exception.getMessage(), exception);
                        future.completeExceptionally(
                            new KafkaPublishException(
                                "Failed to publish event: " + exception.getMessage(),
                                topic,
                                eventType,
                                exception
                            )
                        );
                    } else {
                        log.info("Successfully published {} to topic {} with key {} (partition: {}, offset: {})",
                            eventType, topic, key,
                            result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset());
                        future.complete(null);
                    }
                });

            return future;

        } catch (Exception e) {
            log.error("Error publishing {} to topic {}", eventType, topic, e);
            throw new KafkaPublishException(
                "Failed to publish event: " + e.getMessage(),
                topic,
                eventType,
                e
            );
        }
    }
}
