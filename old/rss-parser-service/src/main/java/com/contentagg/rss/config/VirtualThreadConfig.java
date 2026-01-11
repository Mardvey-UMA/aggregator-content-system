package com.contentagg.rss.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Configure Virtual Threads for async task execution.
 *
 * Virtual Threads (Project Loom) are ideal for I/O-bound operations:
 * - RSS feed fetching (HTTP)
 * - Image downloading
 * - Kafka publishing
 * - MinIO uploads
 *
 * Virtual threads are lightweight and managed by JVM, allowing
 * millions of concurrent threads without performance degradation.
 *
 * Copied from habr-parser-service/VirtualThreadConfig.java
 */
@Configuration
public class VirtualThreadConfig {

    private static final Logger log = LoggerFactory.getLogger(VirtualThreadConfig.class);

    @Bean
    public ExecutorService virtualThreadExecutor() {
        ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
        log.info("Virtual Thread executor created");
        return executor;
    }
}
