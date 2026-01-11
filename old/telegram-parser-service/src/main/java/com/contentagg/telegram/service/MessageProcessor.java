package com.contentagg.telegram.service;

import com.contentagg.common.api.RawContent;
import com.contentagg.common.config.SourceConfig;
import it.tdlight.jni.TdApi;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

@Service
public class MessageProcessor {

    private static final Logger log = LoggerFactory.getLogger(MessageProcessor.class);

    private final MediaDownloader mediaDownloader;
    private final KafkaMessagePublisher kafkaPublisher;
    private final IdempotencyChecker idempotencyChecker;

    public MessageProcessor(
            MediaDownloader mediaDownloader,
            KafkaMessagePublisher kafkaPublisher,
            IdempotencyChecker idempotencyChecker) {
        this.mediaDownloader = mediaDownloader;
        this.kafkaPublisher = kafkaPublisher;
        this.idempotencyChecker = idempotencyChecker;
    }

    public void process(TdApi.Message message, TdApi.Chat channel, SourceConfig config) {
        log.debug("Processing message {} from {}", message.id, channel.title);

        try {
            // Extract text
            String text = extractText(message);

            // Calculate content hash
            String contentHash = calculateHash(channel.id, message.id, text);

            // Check idempotency
            if (idempotencyChecker.isDuplicate(contentHash)) {
                log.debug("Duplicate message detected, skipping: {}", message.id);
                return;
            }

            // Download media if enabled
            List<String> mediaPaths = new ArrayList<>();
            Boolean downloadMedia = (Boolean) config.getConfig()
                    .getOrDefault("downloadMedia", true);

            if (downloadMedia) {
                mediaPaths = mediaDownloader.downloadMedia(message, channel);
            }

            // Build Protobuf message
            RawContent.Builder contentBuilder = RawContent.newBuilder()
                    .setContentId(String.valueOf(message.id))
                    .setSourceType("TELEGRAM_CHANNEL")
                    .setSourceId(String.valueOf(channel.id))
                    .setPublishedAt(message.date)
                    .setText(text)
                    .setContentHash(contentHash);

            // Add media
            for (String mediaPath : mediaPaths) {
                contentBuilder.addMedia(
                        com.contentagg.common.api.Media.newBuilder()
                                .setMediaId(mediaPath)
                                .setMinioPath(mediaPath)
                                .build()
                );
            }

            RawContent rawContent = contentBuilder.build();

            // Publish to Kafka
            kafkaPublisher.publish(rawContent);

            // Mark as processed
            idempotencyChecker.markProcessed(contentHash);

            log.info("Message processed successfully: {} from {}",
                    message.id, channel.title);

        } catch (Exception e) {
            log.error("Failed to process message {}: {}", message.id, e.getMessage(), e);
        }
    }

    private String extractText(TdApi.Message message) {
        return switch (message.content) {
            case TdApi.MessageText text -> text.text.text;
            case TdApi.MessagePhoto photo -> photo.caption.text;
            case TdApi.MessageVideo video -> video.caption.text;
            case TdApi.MessageDocument doc -> doc.caption.text;
            case TdApi.MessageAudio audio -> audio.caption.text;
            default -> "";
        };
    }

    private String calculateHash(long chatId, long messageId, String text) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String input = chatId + ":" + messageId + ":" + text;
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));

            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();

        } catch (Exception e) {
            throw new RuntimeException("Failed to calculate hash", e);
        }
    }
}
