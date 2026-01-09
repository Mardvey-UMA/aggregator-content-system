package com.contentagg.habr.health;

import com.contentagg.habr.service.SourceManager;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Health indicator for Habr Parser Service.
 * 
 * Copied from telegram-parser-service/TelegramParserHealthIndicator.java
 * 
 * Reports:
 * - Service name
 * - Active source count
 * 
 * Exposed via: /actuator/health
 */
@Component
public class HabrParserHealthIndicator implements HealthIndicator {

    private final SourceManager sourceManager;

    public HabrParserHealthIndicator(SourceManager sourceManager) {
        this.sourceManager = sourceManager;
    }

    @Override
    public Health health() {
        int activeSources = sourceManager.getActiveSourceCount();

        return Health.up()
                .withDetail("service", "habr-parser")
                .withDetail("activeSources", activeSources)
                .build();
    }
}
