package com.contentagg.vcru.health;

import com.contentagg.vcru.service.SourceManager;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Health indicator for Vcru Parser Service.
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
public class VcruParserHealthIndicator implements HealthIndicator {

    private final SourceManager sourceManager;

    public VcruParserHealthIndicator(SourceManager sourceManager) {
        this.sourceManager = sourceManager;
    }

    @Override
    public Health health() {
        int activeSources = sourceManager.getActiveSourceCount();

        return Health.up()
                .withDetail("service", "vcru-parser")
                .withDetail("activeSources", activeSources)
                .build();
    }
}
