package com.contentagg.telegram.service;

import com.contentagg.common.config.ConfigClient;
import com.contentagg.common.config.SourceConfig;
import it.tdlight.client.SimpleTelegramClient;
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

@Service
public class ChannelManager {

    private static final Logger log = LoggerFactory.getLogger(ChannelManager.class);

    private final ConfigClient configClient;
    private final SimpleTelegramClient telegramClient;
    private final MessageProcessor messageProcessor;

    private final ExecutorService virtualThreadExecutor;
    private final Map<String, ChannelListener> activeListeners;

    public ChannelManager(
            ConfigClient configClient,
            SimpleTelegramClient telegramClient,
            MessageProcessor messageProcessor,
            ExecutorService virtualThreadExecutor) {
        this.configClient = configClient;
        this.telegramClient = telegramClient;
        this.messageProcessor = messageProcessor;
        this.virtualThreadExecutor = virtualThreadExecutor;
        this.activeListeners = new ConcurrentHashMap<>();
    }

    @PostConstruct
    public void start() {
        log.info("Starting Channel Manager");

        // Register config change listener
        configClient.addChangeListener(this::onConfigChanged);

        // Initial load
        List<SourceConfig> initialConfigs = configClient.getConfigs();
        startChannels(initialConfigs);

        log.info("Channel Manager started with {} channels", activeListeners.size());
    }

    @PreDestroy
    public void shutdown() {
        log.info("Shutting down Channel Manager");

        // Stop all listeners
        activeListeners.values().forEach(ChannelListener::stop);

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

        log.info("Channel Manager shutdown complete");
    }

    private void onConfigChanged(List<SourceConfig> newConfigs) {
        log.info("Configuration changed, updating channels");

        // Calculate diff
        var currentChannels = activeListeners.keySet();
        var newChannels = newConfigs.stream()
                .filter(config -> Boolean.TRUE.equals(config.getEnabled()))
                .map(config -> (String) config.getConfig().get("channelUsername"))
                .toList();

        // Stop removed channels
        currentChannels.stream()
                .filter(channel -> !newChannels.contains(channel))
                .forEach(this::stopChannel);

        // Start new channels
        newConfigs.stream()
                .filter(config -> Boolean.TRUE.equals(config.getEnabled()))
                .filter(config -> {
                    String username = (String) config.getConfig().get("channelUsername");
                    return !activeListeners.containsKey(username);
                })
                .forEach(this::startChannel);

        log.info("Channel update complete: {} active", activeListeners.size());
    }

    private void startChannels(List<SourceConfig> configs) {
        configs.stream()
                .filter(config -> Boolean.TRUE.equals(config.getEnabled()))
                .forEach(this::startChannel);
    }

    private void startChannel(SourceConfig config) {
        String channelUsername = (String) config.getConfig().get("channelUsername");

        if (activeListeners.containsKey(channelUsername)) {
            log.warn("Channel {} already active", channelUsername);
            return;
        }

        log.info("Starting listener for channel: {}", channelUsername);

        ChannelListener listener = new ChannelListener(
                telegramClient,
                channelUsername,
                config,
                messageProcessor
        );

        activeListeners.put(channelUsername, listener);

        // Submit to Virtual Thread executor
        virtualThreadExecutor.submit(listener);
    }

    private void stopChannel(String channelUsername) {
        ChannelListener listener = activeListeners.remove(channelUsername);
        if (listener != null) {
            log.info("Stopping listener for channel: {}", channelUsername);
            listener.stop();
        }
    }

    public int getActiveChannelCount() {
        return activeListeners.size();
    }
}
