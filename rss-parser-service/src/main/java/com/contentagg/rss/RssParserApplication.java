package com.contentagg.rss;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * RSS Parser Service - Universal RSS/Atom feed parser.
 *
 * Features:
 * - RSS 2.0, Atom, RSS 1.0 support via Rome library
 * - GUID-based deduplication
 * - Media extraction from multiple sources (media:content, enclosures, img tags)
 * - Virtual Threads for I/O operations
 * - Config Service integration
 * - Kafka publishing (Protobuf)
 * - MinIO media storage
 *
 * This is the SIMPLEST parser because:
 * - No API authentication required
 * - Rome library handles all RSS complexity
 * - Standard feed formats
 * - Built-in unique identifiers (GUID)
 *
 * Port: 8085
 * Topic: raw-content-rss
 *
 * Reference: phase-5.md Part 3: RSS Parser Service
 */
@SpringBootApplication(scanBasePackages = {
        "com.contentagg.rss",
        "com.contentagg.common"  // Include all common modules
})
@EnableConfigurationProperties
public class RssParserApplication {

    public static void main(String[] args) {
        SpringApplication.run(RssParserApplication.class, args);
    }
}
