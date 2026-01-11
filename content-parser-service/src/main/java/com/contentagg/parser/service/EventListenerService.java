package com.contentagg.parser.service;

import com.contentagg.parser.proto.ContentParsedEvent;
import com.contentagg.parser.proto.ParsingErrorEvent;
import com.contentagg.parser.proto.ParsingStatsEvent;
import com.google.protobuf.InvalidProtocolBufferException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

/**
 * Слушатель Kafka событий
 * На данном этапе это заготовка для будущей интеграции
 */
@Service
public class EventListenerService {

    private static final Logger log = LoggerFactory.getLogger(EventListenerService.class);

    /**
     * Слушатель: контент спарсен
     */
    @KafkaListener(
        topics = "${kafka.topics.content-parsed}",
        groupId = "content-parser-listener-group",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void onContentParsed(
        @Payload byte[] data,
        @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
        @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
        @Header(KafkaHeaders.OFFSET) long offset
    ) {
        try {
            ContentParsedEvent event = ContentParsedEvent.parseFrom(data);
            log.info("Received ContentParsedEvent from topic {}: contentId={}, source={}, partition={}, offset={}",
                topic, event.getContentId(), event.getSourceType(), partition, offset);

            // TODO: Реализовать обработку в ЭТАПЕ 9 (S3 Upload)
        } catch (InvalidProtocolBufferException e) {
            log.error("Failed to parse ContentParsedEvent from topic {}: partition={}, offset={}",
                topic, partition, offset, e);
        }
    }

    /**
     * Слушатель: ошибка парсинга
     */
    @KafkaListener(
        topics = "${kafka.topics.parsing-error}",
        groupId = "content-parser-listener-group",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void onParsingError(
        @Payload byte[] data,
        @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
        @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
        @Header(KafkaHeaders.OFFSET) long offset
    ) {
        try {
            ParsingErrorEvent event = ParsingErrorEvent.parseFrom(data);
            log.error("Received ParsingErrorEvent from topic {}: source={}, error={}, partition={}, offset={}",
                topic, event.getSourceType(), event.getErrorMessage(), partition, offset);

            // TODO: Реализовать логирование ошибок в БД
        } catch (InvalidProtocolBufferException e) {
            log.error("Failed to parse ParsingErrorEvent from topic {}: partition={}, offset={}",
                topic, partition, offset, e);
        }
    }

    /**
     * Слушатель: статистика парсинга
     */
    @KafkaListener(
        topics = "${kafka.topics.parsing-stats}",
        groupId = "content-parser-listener-group",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void onParsingStats(
        @Payload byte[] data,
        @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
        @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
        @Header(KafkaHeaders.OFFSET) long offset
    ) {
        try {
            ParsingStatsEvent event = ParsingStatsEvent.parseFrom(data);
            log.info("Received ParsingStatsEvent from topic {}: source={}, date={}, total={}, success={}, errors={}, partition={}, offset={}",
                topic, event.getSourceType(), event.getParseDate(),
                event.getTotalItems(), event.getSuccessCount(), event.getErrorCount(),
                partition, offset);

            // TODO: Реализовать сохранение статистики в БД
        } catch (InvalidProtocolBufferException e) {
            log.error("Failed to parse ParsingStatsEvent from topic {}: partition={}, offset={}",
                topic, partition, offset, e);
        }
    }
}
