package com.contentagg.aggregator.health;

import com.contentagg.aggregator.repository.ContentRepository;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Custom health indicator for Content Aggregator Service.
 * Checks database connectivity and provides service statistics.
 */
@Component
public class ContentAggregatorHealthIndicator implements HealthIndicator {

    private final ContentRepository contentRepository;

    public ContentAggregatorHealthIndicator(ContentRepository contentRepository) {
        this.contentRepository = contentRepository;
    }

    @Override
    public Health health() {
        try {
            // Check database connectivity by counting records
            long totalContent = contentRepository.count();

            return Health.up()
                    .withDetail("service", "content-aggregator-service")
                    .withDetail("description", "Content aggregation and deduplication service")
                    .withDetail("database", "connected")
                    .withDetail("total_content", totalContent)
                    .withDetail("kafka_topics", new String[]{
                            "raw-content-telegram",
                            "raw-content-habr",
                            "raw-content-vcru",
                            "raw-content-rss"
                    })
                    .withDetail("output_topic", "unified-content")
                    .build();

        } catch (Exception e) {
            return Health.down()
                    .withDetail("service", "content-aggregator-service")
                    .withDetail("error", e.getMessage())
                    .withException(e)
                    .build();
        }
    }
}
