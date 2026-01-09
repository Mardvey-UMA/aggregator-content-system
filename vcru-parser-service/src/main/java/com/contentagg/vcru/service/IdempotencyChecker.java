package com.contentagg.vcru.service;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * In-memory cache to prevent duplicate article processing.
 * 
 * Copied directly from telegram-parser-service/IdempotencyChecker.java
 * 
 * No changes needed - works for any content hash.
 */
@Component
public class IdempotencyChecker {

    private final Cache<String, Boolean> processedHashes;

    public IdempotencyChecker() {
        this.processedHashes = CacheBuilder.newBuilder()
                .expireAfterWrite(Duration.ofHours(24))
                .maximumSize(100_000)
                .build();
    }

    public boolean isDuplicate(String contentHash) {
        return processedHashes.getIfPresent(contentHash) != null;
    }

    public void markProcessed(String contentHash) {
        processedHashes.put(contentHash, Boolean.TRUE);
    }
}
