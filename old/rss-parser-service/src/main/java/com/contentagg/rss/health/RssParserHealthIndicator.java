package com.contentagg.rss.health;

import com.contentagg.rss.service.FeedManager;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Health indicator for RSS Parser Service.
 *
 * Reports:
 * - Service name
 * - Active feed count
 *
 * Exposed via: /actuator/health
 *
 * Copied from habr-parser-service/HabrParserHealthIndicator.java
 */
@Component
public class RssParserHealthIndicator implements HealthIndicator {

    private final FeedManager feedManager;

    public RssParserHealthIndicator(FeedManager feedManager) {
        this.feedManager = feedManager;
    }

    @Override
    public Health health() {
        int activeFeeds = feedManager.getActiveFeedCount();

        return Health.up()
                .withDetail("service", "rss-parser")
                .withDetail("activeFeeds", activeFeeds)
                .build();
    }
}
