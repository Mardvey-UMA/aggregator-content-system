package com.contentagg.parser.service;

import com.contentagg.parser.dto.config.ParserConfigDto;
import com.contentagg.parser.dto.config.VcruConfigDto;
import com.contentagg.parser.enums.SourceType;
import com.contentagg.parser.httpclient.ConfigServiceClient;
import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Service
public class ConfigCacheService {

    private static final Logger log = LoggerFactory.getLogger(ConfigCacheService.class);

    private static final String CONFIG_CACHE_PREFIX = "config:parser:";
    private static final String VCRU_SOURCE_ID_PREFIX = "config:vcru:source_id:";

    private final ConfigServiceClient configServiceClient;
    private final RedissonClient redissonClient;
    private final int defaultCacheTtlHours;

    public ConfigCacheService(ConfigServiceClient configServiceClient,
                             RedissonClient redissonClient,
                             @Value("${config.cache-ttl-hours:24}") int defaultCacheTtlHours) {
        this.configServiceClient = configServiceClient;
        this.redissonClient = redissonClient;
        this.defaultCacheTtlHours = defaultCacheTtlHours;
    }

    /**
     * Получить конфигурацию парсера (с кешированием)
     */
    public Optional<ParserConfigDto> getParserConfig(SourceType sourceType) {
        String cacheKey = CONFIG_CACHE_PREFIX + sourceType.name().toLowerCase();

        // Пытаемся получить из кеша
        RBucket<ParserConfigDto> bucket = redissonClient.getBucket(cacheKey);
        if (bucket.isExists()) {
            log.info("Parser config found in cache for source: {}", sourceType);
            return Optional.of(bucket.get());
        }

        // Если не в кеше, получаем из Config Service
        Optional<ParserConfigDto> configOpt = configServiceClient.getParserConfig(sourceType);

        if (configOpt.isPresent()) {
            ParserConfigDto config = configOpt.get();

            // Определяем TTL
            int ttlHours = determineTTL(config);

            // Сохраняем в кеш
            bucket.set(config, ttlHours, TimeUnit.HOURS);
            log.info("Parser config cached for source: {} with TTL: {} hours", sourceType, ttlHours);
        } else {
            log.warn("Failed to fetch parser config for source: {}", sourceType);
        }

        return configOpt;
    }

    /**
     * Инвалидировать кеш конфигурации
     */
    public void invalidateParserConfig(SourceType sourceType) {
        String cacheKey = CONFIG_CACHE_PREFIX + sourceType.name().toLowerCase();
        RBucket<ParserConfigDto> bucket = redissonClient.getBucket(cacheKey);
        bucket.delete();
        log.info("Parser config cache invalidated for source: {}", sourceType);
    }

    /**
     * Получить и кешировать VC.ru source_id
     * Избегаем дублирующих запросов: если source_id null в конфиге, первый запрос его получит и сохранит
     */
    public Optional<String> getVcruSourceId(String companyProfileName) {
        String cacheKey = VCRU_SOURCE_ID_PREFIX + companyProfileName;

        // Пытаемся получить из кеша
        RBucket<String> bucket = redissonClient.getBucket(cacheKey);
        if (bucket.isExists()) {
            String sourceId = bucket.get();
            if (!"null".equals(sourceId)) {
                log.info("VC.ru source_id found in cache for company: {}", companyProfileName);
                return Optional.of(sourceId);
            }
        }

        // Если не в кеше, нужно получить текущую конфигурацию
        Optional<ParserConfigDto> configOpt = getParserConfig(SourceType.VCRU);

        if (configOpt.isPresent() && configOpt.get().getVcruConfig() != null) {
            VcruConfigDto vcruConfig = configOpt.get().getVcruConfig();

            String sourceId = vcruConfig.getCompanySourceId();

            if (sourceId != null && !sourceId.isEmpty()) {
                // Кешируем на 24 часа
                bucket.set(sourceId, 24, TimeUnit.HOURS);
                log.info("VC.ru source_id cached for company: {}", companyProfileName);
                return Optional.of(sourceId);
            } else {
                // Если source_id null, это значит его нужно получить через API
                // Кешируем "null" чтобы не делать дублирующие запросы
                bucket.set("null", 1, TimeUnit.HOURS);
                log.warn("VC.ru source_id is null for company: {}", companyProfileName);
                return Optional.empty();
            }
        }

        return Optional.empty();
    }

    /**
     * Обновить VC.ru source_id в кеше (когда его получим через API)
     */
    public void updateVcruSourceId(String companyProfileName, String sourceId) {
        String cacheKey = VCRU_SOURCE_ID_PREFIX + companyProfileName;
        RBucket<String> bucket = redissonClient.getBucket(cacheKey);
        bucket.set(sourceId, 24, TimeUnit.HOURS);
        log.info("VC.ru source_id updated in cache for company: {} -> {}", companyProfileName, sourceId);
    }

    /**
     * Получить все кешированные конфигурации
     */
    public int getConfigsCacheSize() {
        return (int) redissonClient.getKeys()
            .getKeysStreamByPattern(CONFIG_CACHE_PREFIX + "*")
            .count();
    }

    /**
     * Очистить все кеши конфигураций
     */
    public void clearAllConfigs() {
        redissonClient.getKeys().deleteByPattern(CONFIG_CACHE_PREFIX + "*");
        log.info("All parser configs cache cleared");
    }

    /**
     * Определить TTL в зависимости от источника
     */
    private int determineTTL(ParserConfigDto config) {
        if (config.getVcruConfig() != null && config.getVcruConfig().getCacheTtlHours() != null) {
            return config.getVcruConfig().getCacheTtlHours();
        }
        if (config.getRssConfig() != null && config.getRssConfig().getCacheTtlHours() != null) {
            return config.getRssConfig().getCacheTtlHours();
        }
        return defaultCacheTtlHours;
    }
}
