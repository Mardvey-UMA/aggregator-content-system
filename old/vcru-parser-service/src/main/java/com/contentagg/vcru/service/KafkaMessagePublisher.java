package com.contentagg.vcru.service;

import com.contentagg.common.api.RawContent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

/**
 * Publishes RawContent messages to Kafka.
 * 
 * Copied directly from telegram-parser-service/KafkaMessagePublisher.java
 * 
 * No changes needed - just different package and topic name (via config).
 */
@Service
public class KafkaMessagePublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaMessagePublisher.class);

    private final KafkaTemplate<String, RawContent> kafkaTemplate;

    @Value("${kafka.topics.raw-content}")
    private String topic;

    public KafkaMessagePublisher(KafkaTemplate<String, RawContent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publish(RawContent content) {
        String key = content.getSourceId() + ":" + content.getContentId();

        CompletableFuture<SendResult<String, RawContent>> future =
                kafkaTemplate.send(topic, key, content);

        future.whenComplete((result, ex) -> {
            if (ex == null) {
                log.debug("Published message to Kafka: partition={}, offset={}",
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
            } else {
                log.error("Failed to publish message to Kafka", ex);
            }
        });
    }
}
