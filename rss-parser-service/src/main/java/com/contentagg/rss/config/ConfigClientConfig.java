package com.contentagg.rss.config;

import com.contentagg.common.config.ConfigClient;
import com.contentagg.common.config.ConfigClientProperties;
import com.contentagg.common.domain.SourceType;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Configuration for ConfigClient bean.
 *
 * Creates and configures the ConfigClient that polls the Config Service
 * for RSS feed source configurations.
 *
 * Copied from telegram-parser-service/ConfigClientConfig.java
 */
@Configuration
public class ConfigClientConfig {

    private static final Logger log = LoggerFactory.getLogger(ConfigClientConfig.class);

    @Value("${config.service.url}")
    private String configServiceUrl;

    @Value("${config.service.source-type}")
    private String sourceType;

    @Value("${config.service.poll-interval:30s}")
    private Duration pollInterval;

    @Value("${config.service.cache-ttl:1m}")
    private Duration cacheTtl;

    private ConfigClient configClient;

    @Bean
    public ConfigClient configClient() {
        log.info("Creating ConfigClient bean: url={}, type={}, pollInterval={}",
                configServiceUrl, sourceType, pollInterval);

        ConfigClientProperties properties = ConfigClientProperties.builder()
                .configServiceUrl(configServiceUrl)
                .sourceType(SourceType.valueOf(sourceType))
                .pollInterval(pollInterval)
                .cacheTtl(cacheTtl)
                .maxRetryAttempts(3)
                .retryBackoff(Duration.ofSeconds(2))
                .circuitBreakerFailureThreshold(50)
                .circuitBreakerWaitDuration(Duration.ofSeconds(30))
                .httpConnectTimeout(Duration.ofSeconds(5))
                .httpReadTimeout(Duration.ofSeconds(10))
                .build();

        this.configClient = new ConfigClient(properties);

        log.info("ConfigClient created successfully");
        return configClient;
    }

    @PreDestroy
    public void cleanup() {
        if (configClient != null) {
            log.info("Shutting down ConfigClient");
            try {
                configClient.shutdown();
                log.info("ConfigClient shutdown complete");
            } catch (Exception e) {
                log.error("Error during ConfigClient shutdown", e);
            }
        }
    }
}
