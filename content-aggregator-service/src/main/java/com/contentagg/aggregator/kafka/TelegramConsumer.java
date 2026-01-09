package com.contentagg.aggregator.kafka;

import com.contentagg.aggregator.service.ContentProcessor;
import com.contentagg.common.api.RawContent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

/**
 * Kafka consumer for Telegram raw content messages.
 * Listens to the raw-content-telegram topic.
 */
@Component
public class TelegramConsumer extends RawContentConsumer {

    private static final Logger log = LoggerFactory.getLogger(TelegramConsumer.class);

    public TelegramConsumer(ContentProcessor contentProcessor) {
        super(contentProcessor);
    }

    @KafkaListener(
            topics = "${kafka.topics.input.telegram}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consume(RawContent rawContent, Acknowledgment ack) {
        log.debug("TelegramConsumer received message: {}", rawContent.getContentId());
        processMessage(rawContent, ack);
    }
}
