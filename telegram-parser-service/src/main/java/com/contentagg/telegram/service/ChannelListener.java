package com.contentagg.telegram.service;

import com.contentagg.common.config.SourceConfig;
import it.tdlight.client.SimpleTelegramClient;
import it.tdlight.jni.TdApi;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

public class ChannelListener implements Runnable {

    private static final Logger log = LoggerFactory.getLogger(ChannelListener.class);

    private final SimpleTelegramClient client;
    private final String channelUsername;
    private final SourceConfig config;
    private final MessageProcessor messageProcessor;

    private final AtomicBoolean running = new AtomicBoolean(true);
    private TdApi.Chat channel;
    private long lastProcessedMessageId = 0;

    public ChannelListener(
            SimpleTelegramClient client,
            String channelUsername,
            SourceConfig config,
            MessageProcessor messageProcessor) {
        this.client = client;
        this.channelUsername = channelUsername;
        this.config = config;
        this.messageProcessor = messageProcessor;
    }

    @Override
    public void run() {
        String threadInfo = Thread.currentThread().toString();
        log.info("ChannelListener started on {}: {}", threadInfo, channelUsername);

        try {
            if (!findChannel()) {
                log.error("Failed to find channel: {}", channelUsername);
                return;
            }

            openChat();
            registerMessageHandler();
            loadInitialHistory();

            // Keep thread alive
            while (running.get()) {
                Thread.sleep(10000);
            }

        } catch (InterruptedException e) {
            log.info("ChannelListener interrupted: {}", channelUsername);
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            log.error("Error in ChannelListener: {}", channelUsername, e);
        } finally {
            closeChat();
        }

        log.info("ChannelListener stopped: {}", channelUsername);
    }

    private boolean findChannel() {
        try {
            TdApi.SearchPublicChat request = new TdApi.SearchPublicChat(channelUsername);
            CompletableFuture<TdApi.Chat> future = new CompletableFuture<>();

            client.send(request, result -> {
                if (result.isError()) {
                    future.completeExceptionally(
                            new RuntimeException(result.getError().message));
                } else {
                    future.complete((TdApi.Chat) result.get());
                }
            });

            channel = future.join();
            log.info("Found channel: {} (ID: {})", channel.title, channel.id);
            return true;

        } catch (Exception e) {
            log.error("Failed to find channel: {}", channelUsername, e);
            return false;
        }
    }

    private void openChat() {
        try {
            TdApi.OpenChat request = new TdApi.OpenChat(channel.id);
            CompletableFuture<TdApi.Ok> future = new CompletableFuture<>();

            client.send(request, result -> {
                if (result.isError()) {
                    log.warn("Failed to open chat: {}", result.getError().message);
                } else {
                    future.complete((TdApi.Ok) result.get());
                }
            });

            future.join();
            log.info("Chat opened: {}", channelUsername);

        } catch (Exception e) {
            log.error("Error opening chat: {}", channelUsername, e);
        }
    }

    private void registerMessageHandler() {
        client.addUpdateHandler(TdApi.UpdateNewMessage.class, update -> {
            TdApi.Message message = update.message;

            if (message.chatId == channel.id && message.id > lastProcessedMessageId) {
                log.info("New message received: {} in {}",
                        message.id, channelUsername);

                // Process in Virtual Thread (already in one, but for clarity)
                processMessage(message);
                lastProcessedMessageId = message.id;
            }
        });

        log.info("Message handler registered for: {}", channelUsername);
    }

    private void loadInitialHistory() {
        Integer historyLimit = (Integer) config.getConfig()
                .getOrDefault("initialHistoryLimit", 10);

        log.info("Loading initial history ({} messages): {}",
                historyLimit, channelUsername);

        try {
            TdApi.GetChatHistory request = new TdApi.GetChatHistory(
                    channel.id, 0, 0, historyLimit, false);

            CompletableFuture<TdApi.Messages> future = new CompletableFuture<>();

            client.send(request, result -> {
                if (result.isError()) {
                    future.completeExceptionally(
                            new RuntimeException(result.getError().message));
                } else {
                    future.complete((TdApi.Messages) result.get());
                }
            });

            TdApi.Messages messages = future.join();

            // Process in reverse (oldest first)
            for (int i = messages.messages.length - 1; i >= 0; i--) {
                processMessage(messages.messages[i]);
                if (messages.messages[i].id > lastProcessedMessageId) {
                    lastProcessedMessageId = messages.messages[i].id;
                }
            }

            log.info("Initial history loaded: {} (last message ID: {})",
                    channelUsername, lastProcessedMessageId);

        } catch (Exception e) {
            log.error("Failed to load history: {}", channelUsername, e);
        }
    }

    private void processMessage(TdApi.Message message) {
        // Delegate to MessageProcessor (runs in Virtual Thread)
        Thread.startVirtualThread(() -> {
            try {
                messageProcessor.process(message, channel, config);
            } catch (Exception e) {
                log.error("Failed to process message {}: {}",
                        message.id, channelUsername, e);
            }
        });
    }

    private void closeChat() {
        try {
            TdApi.CloseChat request = new TdApi.CloseChat(channel.id);
            client.send(request, result -> {
            });
        } catch (Exception e) {
            log.error("Error closing chat: {}", e.getMessage());
        }
    }

    public void stop() {
        running.set(false);
    }
}
