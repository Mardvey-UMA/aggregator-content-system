package com.contentagg.habr.service;

import com.contentagg.common.config.ConfigClient;
import com.contentagg.common.config.SourceConfig;
import com.contentagg.habr.client.HabrApiClient;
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
 * Manages lifecycle of Habr source pollers.
 * 
 * Copied from telegram-parser-service/ChannelManager.java
 * 
 * Key differences:
 * - ChannelListener → SourcePoller
 * - TDLib client → HabrApiClient
 * - channelUsername → sourceId (UUID)
 * 
 * Responsibilities:
 * - Listen to Config Service changes
 * - Start/stop pollers dynamically
 * - Manage Virtual Thread executor
 */
@Service
public class SourceManager {

    private static final Logger log = LoggerFactory.getLogger(SourceManager.class);

    private final ConfigClient configClient;
    private final HabrApiClient habrApiClient;
    private final ArticleProcessor articleProcessor;

    private final ExecutorService virtualThreadExecutor;
    private final Map<String, SourcePoller> activePollers;

    public SourceManager(
            ConfigClient configClient,
            HabrApiClient habrApiClient,
            ArticleProcessor articleProcessor,
            ExecutorService virtualThreadExecutor) {
        this.configClient = configClient;
        this.habrApiClient = habrApiClient;
        this.articleProcessor = articleProcessor;
        this.virtualThreadExecutor = virtualThreadExecutor;
        this.activePollers = new ConcurrentHashMap<>();
    }

    @PostConstruct
    public void start() {
        log.info("Starting Source Manager");

        // Register config change listener
        configClient.addChangeListener(this::onConfigChanged);

        // Initial load
        List<SourceConfig> initialConfigs = configClient.getConfigs();
        startSources(initialConfigs);

        log.info("Source Manager started with {} sources", activePollers.size());
    }

    @PreDestroy
    public void shutdown() {
        log.info("Shutting down Source Manager");

        // Stop all pollers
        activePollers.values().forEach(SourcePoller::stop);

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

        log.info("Source Manager shutdown complete");
    }

    private void onConfigChanged(List<SourceConfig> newConfigs) {
        log.info("Configuration changed, updating sources");

        // Calculate diff
        var currentSources = activePollers.keySet();
        var newSources = newConfigs.stream()
                .filter(config -> Boolean.TRUE.equals(config.getEnabled()))
                .map(config -> config.getId().toString())
                .toList();

        // Stop removed sources
        currentSources.stream()
                .filter(sourceId -> !newSources.contains(sourceId))
                .forEach(this::stopSource);

        // Start new sources
        newConfigs.stream()
                .filter(config -> Boolean.TRUE.equals(config.getEnabled()))
                .filter(config -> !activePollers.containsKey(config.getId().toString()))
                .forEach(this::startSource);

        log.info("Source update complete: {} active", activePollers.size());
    }

    private void startSources(List<SourceConfig> configs) {
        configs.stream()
                .filter(config -> Boolean.TRUE.equals(config.getEnabled()))
                .forEach(this::startSource);
    }

    private void startSource(SourceConfig config) {
        String sourceId = config.getId().toString();

        if (activePollers.containsKey(sourceId)) {
            log.warn("Source {} already active", sourceId);
            return;
        }

        log.info("Starting poller for source: {} ({})", 
                config.getSourceName(), config.getSourceType());

        SourcePoller poller = new SourcePoller(
                config,
                habrApiClient,
                articleProcessor
        );

        activePollers.put(sourceId, poller);

        // Submit to Virtual Thread executor
        virtualThreadExecutor.submit(poller);
    }

    private void stopSource(String sourceId) {
        SourcePoller poller = activePollers.remove(sourceId);
        if (poller != null) {
            log.info("Stopping poller for source: {}", sourceId);
            poller.stop();
        }
    }

    public int getActiveSourceCount() {
        return activePollers.size();
    }
}
