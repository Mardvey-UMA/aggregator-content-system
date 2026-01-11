package com.contentagg.aggregator.service;

import com.contentagg.aggregator.domain.UnifiedContent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

/**
 * Publishes unified content to Kafka topic.
 * Converts JPA entities to Protobuf messages for downstream consumers.
 */
@Service
public class UnifiedContentPublisher {

    private static final Logger log = LoggerFactory.getLogger(UnifiedContentPublisher.class);

    private final KafkaTemplate<String, com.contentagg.common.api.UnifiedContent> kafkaTemplate;

    @Value("${kafka.topics.output.unified}")
    private String topic;

    public UnifiedContentPublisher(
            KafkaTemplate<String, com.contentagg.common.api.UnifiedContent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    /**
     * Publish unified content to Kafka topic.
     *
     * @param content the unified content entity
     */
    public void publish(UnifiedContent content) {
        try {
            // Convert entity to Protobuf message
            com.contentagg.common.api.UnifiedContent protoContent = convertToProto(content);

            // Create key: sourceType:id
            String key = content.getSourceType() + ":" + content.getId();

            // Publish to Kafka
            kafkaTemplate.send(topic, key, protoContent)
                    .whenComplete((result, ex) -> {
                        if (ex == null) {
                            log.debug("Published to unified topic: id={}, key={}, partition={}",
                                    content.getId(),
                                    key,
                                    result.getRecordMetadata().partition());
                        } else {
                            log.error("Failed to publish to unified topic: id={}, error={}",
                                    content.getId(),
                                    ex.getMessage(),
                                    ex);
                        }
                    });

        } catch (Exception e) {
            log.error("Exception while publishing content: id={}, error={}",
                    content.getId(),
                    e.getMessage(),
                    e);
            // Don't re-throw - publishing failure shouldn't prevent DB commit
            // Content is already persisted and can be republished if needed
        }
    }

    /**
     * Convert UnifiedContent entity to Protobuf message.
     *
     * @param content the JPA entity
     * @return Protobuf message
     */
    private com.contentagg.common.api.UnifiedContent convertToProto(UnifiedContent content) {
        com.contentagg.common.api.UnifiedContent.Builder builder =
                com.contentagg.common.api.UnifiedContent.newBuilder()
                        .setId(content.getId().toString())
                        .setContentHash(content.getContentHash())
                        .setSourceType(content.getSourceType())
                        .setSourceId(content.getSourceId())
                        .setPublishedAt(content.getPublishedAt().toEpochMilli())
                        .setCreatedAt(content.getCreatedAt().toEpochMilli());

        // Optional fields
        if (content.getTitle() != null) {
            builder.setTitle(content.getTitle());
        }

        if (content.getContent() != null) {
            builder.setContent(content.getContent());
        }

        // Convert metadata map to Protobuf map
        if (content.getMetadata() != null) {
            content.getMetadata().forEach((key, value) ->
                    builder.putMetadata(key, value != null ? value.toString() : "")
            );
        }

        return builder.build();
    }
}
