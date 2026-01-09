package com.contentagg.vcru.service;

import com.contentagg.common.api.RawContent;
import com.contentagg.common.config.SourceConfig;
import com.contentagg.vcru.client.VcruBlockParser;
import com.contentagg.vcru.client.dto.VcruArticle;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.List;

/**
 * Processes VC.ru articles and publishes to Kafka.
 *
 * Key differences from Vcru:
 * - VcruArticle → VcruArticle (block-based content)
 * - VcruHtmlParser → VcruBlockParser (parse blocks instead of HTML)
 * - timePublished (ISO 8601) → date (Unix timestamp)
 * - Hash: vcru:articleId:title
 *
 * Reference: vcru-parser-service/ArticleProcessor.java
 * Python reference: .claude/context/examples/vcru/vc_parser.py lines 224-276
 */
@Service
public class ArticleProcessor {

    private static final Logger log = LoggerFactory.getLogger(ArticleProcessor.class);

    private final MediaDownloader mediaDownloader;
    private final KafkaMessagePublisher kafkaPublisher;
    private final IdempotencyChecker idempotencyChecker;
    private final VcruBlockParser blockParser;

    public ArticleProcessor(
            MediaDownloader mediaDownloader,
            KafkaMessagePublisher kafkaPublisher,
            IdempotencyChecker idempotencyChecker,
            VcruBlockParser blockParser) {
        this.mediaDownloader = mediaDownloader;
        this.kafkaPublisher = kafkaPublisher;
        this.idempotencyChecker = idempotencyChecker;
        this.blockParser = blockParser;
    }

    public void process(VcruArticle article, SourceConfig config) {
        log.debug("Processing article {} - {}", article.id(), article.title());

        try {
            // Calculate content hash
            String contentHash = calculateHash(article.id(), article.title());

            // Check idempotency
            if (idempotencyChecker.isDuplicate(contentHash)) {
                log.debug("Duplicate article detected, skipping: {}", article.id());
                return;
            }

            // Extract image URLs from blocks
            List<String> imageUrls = blockParser.extractImageUrls(article);
            log.debug("Found {} images in article {}", imageUrls.size(), article.id());

            // Download images if enabled
            List<String> mediaPaths;
            Boolean downloadMedia = (Boolean) config.getConfig()
                    .getOrDefault("downloadMedia", true);

            if (downloadMedia && !imageUrls.isEmpty()) {
                mediaPaths = mediaDownloader.downloadImages(imageUrls, article.id().toString());
            } else {
                mediaPaths = List.of();
            }

            // Parse publication timestamp (Unix timestamp → seconds)
            long publishedAt = parseTimestamp(article.date());

            // Extract text from blocks
            String text = blockParser.blocksToPlainText(article.blocks());

            // Build Protobuf message
            RawContent.Builder contentBuilder = RawContent.newBuilder()
                    .setContentId(article.id().toString())
                    .setSourceType(config.getSourceType().name())
                    .setSourceId(config.getId().toString())
                    .setPublishedAt(publishedAt)
                    .setTitle(article.title() != null ? article.title() : "")
                    .setText(text)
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
                    article.id(), article.title(), mediaPaths.size());

        } catch (Exception e) {
            log.error("Failed to process article {}: {}", article.id(), e.getMessage(), e);
        }
    }

    /**
     * Calculate content hash for idempotency.
     *
     * Format: vcru:articleId:title
     */
    private String calculateHash(Long articleId, String title) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String input = "vcru:" + articleId + ":" + (title != null ? title : "");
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
     * Parse Unix timestamp to epoch seconds.
     *
     * VC.ru returns Unix timestamps (seconds since epoch).
     *
     * @param timestamp Unix timestamp in seconds
     * @return Epoch seconds
     */
    private long parseTimestamp(Long timestamp) {
        if (timestamp == null || timestamp == 0) {
            return Instant.now().getEpochSecond();
        }

        return timestamp;
    }
}
