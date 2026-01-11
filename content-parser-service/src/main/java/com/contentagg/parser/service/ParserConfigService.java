package com.contentagg.parser.service;

import com.contentagg.parser.dto.config.*;
import com.contentagg.parser.enums.SourceType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class ParserConfigService {

    private static final Logger log = LoggerFactory.getLogger(ParserConfigService.class);

    private final ConfigCacheService configCacheService;

    public ParserConfigService(ConfigCacheService configCacheService) {
        this.configCacheService = configCacheService;
    }

    /**
     * Получить конфигурацию Habr парсера
     */
    public Optional<HabrConfigDto> getHabrConfig() {
        return configCacheService.getParserConfig(SourceType.HABR)
            .map(ParserConfigDto::getHabrConfig);
    }

    /**
     * Получить конфигурацию VC.ru парсера
     */
    public Optional<VcruConfigDto> getVcruConfig() {
        return configCacheService.getParserConfig(SourceType.VCRU)
            .map(ParserConfigDto::getVcruConfig);
    }

    /**
     * Получить конфигурацию RSS парсера
     */
    public Optional<RssConfigDto> getRssConfig() {
        return configCacheService.getParserConfig(SourceType.RSS)
            .map(ParserConfigDto::getRssConfig);
    }

    /**
     * Проверить включен ли источник
     */
    public boolean isSourceEnabled(SourceType sourceType) {
        return configCacheService.getParserConfig(sourceType)
            .map(ParserConfigDto::getEnabled)
            .orElse(false);
    }

    /**
     * Получить VC.ru source_id (с кешированием)
     */
    public Optional<String> getVcruSourceId(String companyProfileName) {
        return configCacheService.getVcruSourceId(companyProfileName);
    }

    /**
     * Обновить VC.ru source_id (когда получим от API)
     */
    public void updateVcruSourceId(String companyProfileName, String sourceId) {
        configCacheService.updateVcruSourceId(companyProfileName, sourceId);
    }

    /**
     * Перезагрузить конфигурацию источника
     */
    public void reloadConfig(SourceType sourceType) {
        configCacheService.invalidateParserConfig(sourceType);
        log.info("Configuration reloaded for source: {}", sourceType);
    }

    /**
     * Перезагрузить все конфигурации
     */
    public void reloadAllConfigs() {
        configCacheService.clearAllConfigs();
        log.info("All configurations reloaded");
    }
}
