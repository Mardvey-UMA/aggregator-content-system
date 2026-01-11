package com.contentagg.habr.service;

import com.contentagg.common.api.RawContent;
import com.contentagg.common.config.SourceConfig;
import com.contentagg.habr.client.HabrHtmlParser;
import com.contentagg.habr.client.dto.HabrArticle;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.List;

/**
 * Processes Habr articles and publishes to Kafka.
 * 
 * Copied from telegram-parser-service/MessageProcessor.java
 * 
 * Key differences:
 * - TdApi.Message → HabrArticle
 * - extractText() → direct access to textHtml
 * - TDLib media → HTTP image downloads
 * - Hash: chatId:messageId → habr:articleId:title
 * 
 * Reference: phase-5.md Task 5.4
 */
@Service
public class ArticleProcessor {

    private static final Logger log = LoggerFactory.getLogger(ArticleProcessor.class);

    private final MediaDownloader mediaDownloader;
    private final KafkaMessagePublisher kafkaPublisher;
    private final IdempotencyChecker idempotencyChecker;
    private final HabrHtmlParser htmlParser;

    public ArticleProcessor(
            MediaDownloader mediaDownloader,
            KafkaMessagePublisher kafkaPublisher,
            IdempotencyChecker idempotencyChecker,
            HabrHtmlParser htmlParser) {
        this.mediaDownloader = mediaDownloader;
        this.kafkaPublisher = kafkaPublisher;
        this.idempotencyChecker = idempotencyChecker;
        this.htmlParser = htmlParser;
    }

    public void process(HabrArticle article, SourceConfig config) {
        log.debug("Processing article {} - {}", article.getId(), article.getTitle());

        try {
            // Calculate content hash
            String contentHash = calculateHash(article.getId(), article.getTitle());

            // Check idempotency
            if (idempotencyChecker.isDuplicate(contentHash)) {
                log.debug("Duplicate article detected, skipping: {}", article.getId());
                return;
            }

            // Extract image URLs from article
            List<String> imageUrls = htmlParser.extractImageUrls(article);
            log.debug("Found {} images in article {}", imageUrls.size(), article.getId());

            // Download images if enabled
            List<String> mediaPaths;
            Boolean downloadMedia = (Boolean) config.getConfig()
                    .getOrDefault("downloadMedia", true);

            if (downloadMedia && !imageUrls.isEmpty()) {
                mediaPaths = mediaDownloader.downloadImages(imageUrls, article.getId());
            } else {
                mediaPaths = List.of();
            }

            // Parse publication timestamp
            long publishedAt = parseTimestamp(article.getTimePublished());

            // Build Protobuf message
            RawContent.Builder contentBuilder = RawContent.newBuilder()
                    .setContentId(article.getId())
                    .setSourceType(config.getSourceType().name())
                    .setSourceId(config.getId().toString())
                    .setPublishedAt(publishedAt)
                    .setTitle(article.getTitle() != null ? article.getTitle() : "")
                    .setText(article.getTextHtml() != null ? article.getTextHtml() : "")
                    .setContentHash(contentHash);

            // Add media
            for (String mediaPath : mediaPaths) {
                contentBuilder.addMedia(
                        com.contentagg.common.api.Media.newBuilder()
                                .setMediaId(mediaPath)
                                .setMediaType(com.contentagg.common.api.MediaType.MEDIA_TYPE_PHOTO)
                                .setMinioPath(mediaPath)
                                .build()
                );
            }

            RawContent rawContent = contentBuilder.build();

            // Publish to Kafka
            kafkaPublisher.publish(rawContent);

            // Mark as processed
            idempotencyChecker.markProcessed(contentHash);

            log.info("Article processed successfully: {} - {} ({} images)",
                    article.getId(), article.getTitle(), mediaPaths.size());

        } catch (Exception e) {
            log.error("Failed to process article {}: {}", article.getId(), e.getMessage(), e);
        }
    }

    /**
     * Calculate content hash for idempotency.
     * 
     * Telegram: chatId:messageId:text
     * Habr: habr:articleId:title
     */
    private String calculateHash(String articleId, String title) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String input = "habr:" + articleId + ":" + (title != null ? title : "");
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

    /**
     * Parse ISO 8601 timestamp to Unix epoch seconds.
     * 
     * Example: "2025-11-12T08:00:00+03:00" → 1731394800
     */
    private long parseTimestamp(String dateTime) {
        if (dateTime == null || dateTime.isEmpty()) {
            return Instant.now().getEpochSecond();
        }

        try {
            return Instant.parse(dateTime).getEpochSecond();
        } catch (Exception e) {
            log.warn("Failed to parse timestamp: {}, using current time", dateTime);
            return Instant.now().getEpochSecond();
        }
    }
}
