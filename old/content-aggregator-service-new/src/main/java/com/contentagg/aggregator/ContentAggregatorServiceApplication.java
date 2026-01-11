package com.contentagg.aggregator;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Main application class for Content Aggregator Service.
 * Consumes parsed content and aggregates it into unified storage.
 */
@SpringBootApplication
@EnableCaching
@EnableScheduling
public class ContentAggregatorServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ContentAggregatorServiceApplication.class, args);
    }
}
