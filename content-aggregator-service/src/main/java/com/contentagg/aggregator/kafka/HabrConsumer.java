package com.contentagg.aggregator.kafka;

import com.contentagg.aggregator.service.ContentProcessor;
import com.contentagg.common.api.RawContent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

/**
 * Kafka consumer for Habr raw content messages.
 * Listens to the raw-content-habr topic.
 */
@Component
public class HabrConsumer extends RawContentConsumer {

    private static final Logger log = LoggerFactory.getLogger(HabrConsumer.class);

    public HabrConsumer(ContentProcessor contentProcessor) {
        super(contentProcessor);
    }

    @KafkaListener(
            topics = "${kafka.topics.input.habr}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consume(RawContent rawContent, Acknowledgment ack) {
        log.debug("HabrConsumer received message: {}", rawContent.getContentId());
        processMessage(rawContent, ack);
    }
}
