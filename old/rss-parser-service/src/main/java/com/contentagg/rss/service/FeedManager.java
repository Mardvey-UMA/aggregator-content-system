package com.contentagg.rss.service;

import com.contentagg.common.config.ConfigClient;
import com.contentagg.common.config.SourceConfig;
import com.contentagg.rss.client.RssFeedClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Manages lifecycle of RSS feed pollers.
 *
 * Responsibilities:
 * - Listen to Config Service changes
 * - Start/stop feed pollers dynamically
 * - Manage Virtual Thread executor
 *
 * Copied from habr-parser-service/SourceManager.java
 * Changes:
 * - SourcePoller → FeedPoller
 * - HabrApiClient → RssFeedClient
 * - habr sources → RSS feeds
 */
@Service
public class FeedManager {

    private static final Logger log = LoggerFactory.getLogger(FeedManager.class);

    private final ConfigClient configClient;
    private final RssFeedClient feedClient;
    private final EntryProcessor entryProcessor;

    private final ExecutorService virtualThreadExecutor;
    private final Map<String, FeedPoller> activePollers;

    public FeedManager(
            ConfigClient configClient,
            RssFeedClient feedClient,
            EntryProcessor entryProcessor,
            ExecutorService virtualThreadExecutor) {
        this.configClient = configClient;
        this.feedClient = feedClient;
        this.entryProcessor = entryProcessor;
        this.virtualThreadExecutor = virtualThreadExecutor;
        this.activePollers = new ConcurrentHashMap<>();
    }

    @PostConstruct
    public void start() {
        log.info("Starting Feed Manager");

        // Register config change listener
        configClient.addChangeListener(this::onConfigChanged);

        // Initial load
        List<SourceConfig> initialConfigs = configClient.getConfigs();
        startFeeds(initialConfigs);

        log.info("Feed Manager started with {} feeds", activePollers.size());
    }

    @PreDestroy
    public void shutdown() {
        log.info("Shutting down Feed Manager");

        // Stop all pollers
        activePollers.values().forEach(FeedPoller::stop);

        // Shutdown executor
        virtualThreadExecutor.shutdown();
        try {
            if (!virtualThreadExecutor.awaitTermination(10, TimeUnit.SECONDS)) {
                log.warn("Forcing executor shutdown");
                virtualThreadExecutor.shutdownNow();
            }
        } catch (InterruptedException e) {
            virtualThreadExecutor.shutdownNow();
            Thread.currentThread().interrupt();
        }

        log.info("Feed Manager shutdown complete");
    }

    private void onConfigChanged(List<SourceConfig> newConfigs) {
        log.info("Configuration changed, updating feeds");

        // Calculate diff
        var currentFeeds = activePollers.keySet();
        var newFeeds = newConfigs.stream()
                .filter(config -> Boolean.TRUE.equals(config.getEnabled()))
                .map(config -> config.getId().toString())
                .toList();

        // Stop removed feeds
        currentFeeds.stream()
                .filter(feedId -> !newFeeds.contains(feedId))
                .forEach(this::stopFeed);

        // Start new feeds
        newConfigs.stream()
                .filter(config -> Boolean.TRUE.equals(config.getEnabled()))
                .filter(config -> !activePollers.containsKey(config.getId().toString()))
                .forEach(this::startFeed);

        log.info("Feed update complete: {} active", activePollers.size());
    }

    private void startFeeds(List<SourceConfig> configs) {
        configs.stream()
                .filter(config -> Boolean.TRUE.equals(config.getEnabled()))
                .forEach(this::startFeed);
    }

    private void startFeed(SourceConfig config) {
        String feedId = config.getId().toString();

        if (activePollers.containsKey(feedId)) {
            log.warn("Feed {} already active", feedId);
            return;
        }

        log.info("Starting poller for feed: {} ({})",
                config.getSourceName(), config.getSourceType());

        FeedPoller poller = new FeedPoller(
                config,
                feedClient,
                entryProcessor
        );

        activePollers.put(feedId, poller);

        // Submit to Virtual Thread executor
        virtualThreadExecutor.submit(poller);
    }

    private void stopFeed(String feedId) {
        FeedPoller poller = activePollers.remove(feedId);
        if (poller != null) {
            log.info("Stopping poller for feed: {}", feedId);
            poller.stop();
        }
    }

    public int getActiveFeedCount() {
        return activePollers.size();
    }
}
