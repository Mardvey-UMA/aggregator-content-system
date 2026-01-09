package com.contentagg.rss.service;

import com.contentagg.common.api.RawContent;
import com.contentagg.common.config.SourceConfig;
import com.rometools.rome.feed.synd.SyndContent;
import com.rometools.rome.feed.synd.SyndEnclosure;
import com.rometools.rome.feed.synd.SyndEntry;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Processes RSS feed entries and publishes to Kafka.
 *
 * Entry Processing Pipeline:
 * 1. Extract GUID (unique identifier)
 * 2. Calculate content hash for deduplication
 * 3. Check idempotency
 * 4. Extract media URLs (media:content, enclosures, img tags)
 * 5. Download images to MinIO
 * 6. Build Protobuf RawContent
 * 7. Publish to Kafka
 *
 * This is SIMPLER than Habr's ArticleProcessor:
 * - SyndEntry provides normalized API (no DTO mapping)
 * - GUID is built-in unique identifier
 * - Rome handles timestamp parsing
 * - Multiple media sources standardized by RSS spec
 *
 * Reference: phase-5.md Task 5.4 (EntryProcessor)
 * Template: habr-parser-service/ArticleProcessor.java
 * Python: .claude/context/examples/rss/rss_feed.py:159-216
 */
@Service
public class EntryProcessor {

    private static final Logger log = LoggerFactory.getLogger(EntryProcessor.class);

    private final MediaDownloader mediaDownloader;
    private final KafkaMessagePublisher kafkaPublisher;
    private final IdempotencyChecker idempotencyChecker;

    public EntryProcessor(
            MediaDownloader mediaDownloader,
            KafkaMessagePublisher kafkaPublisher,
            IdempotencyChecker idempotencyChecker) {
        this.mediaDownloader = mediaDownloader;
        this.kafkaPublisher = kafkaPublisher;
        this.idempotencyChecker = idempotencyChecker;
    }

    /**
     * Process RSS feed entry.
     *
     * @param entry SyndEntry from Rome library
     * @param config Source configuration
     */
    public void process(SyndEntry entry, SourceConfig config) {
        // Get unique identifier (GUID or link)
        String guid = extractGuid(entry);
        String title = entry.getTitle() != null ? entry.getTitle() : "Untitled";

        log.debug("Processing entry: {} - {}", guid, title);

        try {
            // Calculate content hash for idempotency
            String contentHash = calculateHash(guid);

            // Check if already processed
            if (idempotencyChecker.isDuplicate(contentHash)) {
                log.debug("Duplicate entry detected, skipping: {}", guid);
                return;
            }

            // Extract image URLs from entry
            List<String> imageUrls = extractImageUrls(entry);
            log.debug("Found {} images in entry {}", imageUrls.size(), guid);

            // Download images if enabled
            List<String> mediaPaths;
            Boolean downloadMedia = (Boolean) config.getConfig()
                    .getOrDefault("downloadMedia", true);

            if (downloadMedia && !imageUrls.isEmpty()) {
                mediaPaths = mediaDownloader.downloadImages(imageUrls, guid);
            } else {
                mediaPaths = List.of();
            }

            // Extract content
            String content = extractContent(entry);

            // Parse publication timestamp
            long publishedAt = parseTimestamp(entry.getPublishedDate());

            // Extract author
            String author = entry.getAuthor() != null ? entry.getAuthor() : "";

            // Build Protobuf message
            RawContent.Builder contentBuilder = RawContent.newBuilder()
                    .setContentId(guid)
                    .setSourceType(config.getSourceType().name())
                    .setSourceId(config.getId().toString())
                    .setPublishedAt(publishedAt)
                    .setTitle(title)
                    .setText(content)
                    .setContentHash(contentHash);

            // Add author metadata
            if (!author.isEmpty()) {
                contentBuilder.putMetadata("author", author);
            }

            // Add link
            if (entry.getLink() != null) {
                contentBuilder.putMetadata("link", entry.getLink());
            }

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

            log.info("Entry processed successfully: {} - {} ({} images)",
                    guid, title, mediaPaths.size());

        } catch (Exception e) {
            log.error("Failed to process entry {}: {}", guid, e.getMessage(), e);
        }
    }

    /**
     * Extract unique identifier (GUID) from entry.
     *
     * Priority:
     * 1. entry.getUri() - RSS GUID
     * 2. entry.getLink() - fallback
     * 3. hash of title + published date
     */
    private String extractGuid(SyndEntry entry) {
        if (entry.getUri() != null && !entry.getUri().isEmpty()) {
            return entry.getUri();
        }

        if (entry.getLink() != null && !entry.getLink().isEmpty()) {
            return entry.getLink();
        }

        // Fallback: generate from title + date
        String title = entry.getTitle() != null ? entry.getTitle() : "";
        Date date = entry.getPublishedDate();
        String dateStr = date != null ? date.toString() : "";

        return "generated:" + (title + dateStr).hashCode();
    }

    /**
     * Extract content text from entry.
     *
     * Priority:
     * 1. entry.getContents() - full content
     * 2. entry.getDescription() - summary
     */
    private String extractContent(SyndEntry entry) {
        // Try full content first
        if (entry.getContents() != null && !entry.getContents().isEmpty()) {
            return entry.getContents().stream()
                    .map(SyndContent::getValue)
                    .collect(Collectors.joining("\n\n"));
        }

        // Fallback to description
        if (entry.getDescription() != null && entry.getDescription().getValue() != null) {
            return entry.getDescription().getValue();
        }

        return "";
    }

    /**
     * Extract image URLs from RSS entry.
     *
     * Sources (Python reference: rss_feed.py:64-103):
     * 1. media:content (media RSS extension)
     * 2. media:thumbnail
     * 3. enclosures (type=image/*)
     * 4. <img> tags in content/description
     */
    private List<String> extractImageUrls(SyndEntry entry) {
        List<String> imageUrls = new ArrayList<>();

        try {
            // 1. Extract from enclosures (standard RSS)
            if (entry.getEnclosures() != null) {
                entry.getEnclosures().stream()
                        .filter(enc -> enc.getType() != null && enc.getType().startsWith("image"))
                        .map(SyndEnclosure::getUrl)
                        .forEach(imageUrls::add);
            }

            // 2. Extract from content HTML
            String contentHtml = extractContent(entry);
            if (contentHtml != null && !contentHtml.isEmpty()) {
                imageUrls.addAll(extractImagesFromHtml(contentHtml));
            }

            // 3. Extract from description HTML
            if (entry.getDescription() != null && entry.getDescription().getValue() != null) {
                String descHtml = entry.getDescription().getValue();
                imageUrls.addAll(extractImagesFromHtml(descHtml));
            }

        } catch (Exception e) {
            log.warn("Error extracting images from entry: {}", e.getMessage());
        }

        // Remove duplicates
        return imageUrls.stream()
                .distinct()
                .filter(url -> url != null && !url.isEmpty())
                .collect(Collectors.toList());
    }

    /**
     * Parse <img> tags from HTML content using JSoup.
     */
    private List<String> extractImagesFromHtml(String html) {
        try {
            Document doc = Jsoup.parse(html);
            Elements imgTags = doc.select("img[src]");

            return imgTags.stream()
                    .map(img -> img.attr("abs:src"))  // Get absolute URL
                    .filter(src -> !src.isEmpty())
                    .collect(Collectors.toList());

        } catch (Exception e) {
            log.warn("Failed to parse images from HTML: {}", e.getMessage());
            return List.of();
        }
    }

    /**
     * Calculate content hash for idempotency.
     *
     * Hash format: SHA-256(rss:guid)
     */
    private String calculateHash(String guid) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String input = "rss:" + guid;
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
     * Parse timestamp to Unix epoch seconds.
     *
     * Rome handles various date formats automatically.
     */
    private long parseTimestamp(Date publishedDate) {
        if (publishedDate == null) {
            return Instant.now().getEpochSecond();
        }

        return publishedDate.toInstant().getEpochSecond();
    }
}
