package com.contentagg.parser.integration.listener;

import com.contentagg.parser.dto.config.ConfigUpdateEventDto;
import com.contentagg.parser.enums.SourceType;
import com.contentagg.parser.service.ParserConfigService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

/**
 * Слушатель изменений конфигурации от Config Service через Kafka
 */
@Service
public class ConfigChangeListener {

    private static final Logger log = LoggerFactory.getLogger(ConfigChangeListener.class);

    private final ParserConfigService parserConfigService;

    public ConfigChangeListener(ParserConfigService parserConfigService) {
        this.parserConfigService = parserConfigService;
    }

    /**
     * Слушатель событий обновления конфигурации
     */
    @KafkaListener(
        topics = "config-updates",
        groupId = "content-parser-config-listener",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void onConfigUpdated(ConfigUpdateEventDto event) {
        try {
            log.info("Received config update event: sourceType={}, eventType={}, configId={}",
                event.getSourceType(), event.getEventType(), event.getConfigId());

            SourceType sourceType = SourceType.valueOf(event.getSourceType().toUpperCase());

            switch (event.getEventType()) {
                case "CREATED":
                case "UPDATED":
                    // Инвалидируем кеш, чтобы новая конфигурация загрузилась при следующем запросе
                    parserConfigService.reloadConfig(sourceType);
                    log.info("Configuration reloaded for source: {}", sourceType);
                    break;

                case "DELETED":
                    // Также инвалидируем кеш при удалении
                    parserConfigService.reloadConfig(sourceType);
                    log.warn("Configuration deleted for source: {}", sourceType);
                    break;

                default:
                    log.warn("Unknown config event type: {}", event.getEventType());
            }

        } catch (IllegalArgumentException e) {
            log.error("Invalid source type in config update event: {}", event.getSourceType(), e);
        } catch (Exception e) {
            log.error("Error processing config update event: {}", event, e);
        }
    }
}
