package com.contentagg.aggregator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Content Aggregator Service - Main Application.
 *
 * Consumes raw content from all parser services (Telegram, Habr, VC.ru, RSS),
 * deduplicates by content hash, stores in PostgreSQL, and publishes to unified topic.
 *
 * Features:
 * - Kafka consumers for 4 raw-content topics
 * - SHA-256 hash deduplication
 * - PostgreSQL storage with partitioning
 * - Full-text search (tsvector)
 * - Unified content publishing
 * - Health checks and metrics
 */
@SpringBootApplication(scanBasePackages = {
        "com.contentagg.aggregator",
        "com.contentagg.common"
})
@EnableKafka
@EnableScheduling
public class ContentAggregatorApplication {

    private static final Logger log = LoggerFactory.getLogger(ContentAggregatorApplication.class);

    public static void main(String[] args) {
        log.info("Starting Content Aggregator Service...");
        SpringApplication.run(ContentAggregatorApplication.class, args);
        log.info("Content Aggregator Service started successfully!");
    }
}
