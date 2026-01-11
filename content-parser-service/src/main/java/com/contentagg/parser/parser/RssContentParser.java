package com.contentagg.parser.parser;

import com.contentagg.parser.dto.ContentParsedEvent;
import com.contentagg.parser.dto.SourceConfigResponse;
import com.contentagg.parser.enums.SourceType;
import com.rometools.rome.feed.synd.SyndEntry;
import com.rometools.rome.feed.synd.SyndFeed;
import com.rometools.rome.io.SyndFeedInput;
import com.rometools.rome.io.XmlReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * RSS feed parser using Rome library.
 * Parses RSS/Atom feeds and converts to ContentParsedEvent.
 */
@Component
public class RssContentParser implements ContentParser {

    private static final Logger log = LoggerFactory.getLogger(RssContentParser.class);

    @Override
    public List<ContentParsedEvent> parse(SourceConfigResponse sourceConfig) {
        List<ContentParsedEvent> events = new ArrayList<>();

        try {
            String feedUrl = sourceConfig.url();
            if (feedUrl == null || feedUrl.isBlank()) {
                feedUrl = sourceConfig.getParameter("feedUrl");
            }

            if (feedUrl == null || feedUrl.isBlank()) {
                log.error("Missing feed URL for source: {}", sourceConfig.name());
                return events;
            }

            log.info("Parsing RSS feed: {} from {}", feedUrl, sourceConfig.name());

            long startTime = System.currentTimeMillis();

            SyndFeedInput input = new SyndFeedInput();
            SyndFeed feed = input.build(new XmlReader(new URL(feedUrl)));

            List<SyndEntry> entries = feed.getEntries();
            Integer maxEntries = sourceConfig.getIntParameter("maxEntries", 100);

            int processed = 0;
            for (SyndEntry entry : entries) {
                if (processed >= maxEntries) {
                    break;
                }

                try {
                    ContentParsedEvent event = convertEntryToEvent(entry, sourceConfig);
                    if (event != null) {
                        events.add(event);
                        processed++;
                    }
                } catch (Exception e) {
                    log.warn("Failed to convert entry: {} - {}", entry.getUri(), e.getMessage());
                }
            }

            long duration = System.currentTimeMillis() - startTime;
            log.info("Parsed RSS feed: {} - {} entries processed in {}ms",
                    sourceConfig.name(), events.size(), duration);

        } catch (Exception e) {
            log.error("Failed to parse RSS feed for source {}: {}",
                    sourceConfig.name(), e.getMessage(), e);
        }

        return events;
    }

    @Override
    public boolean supports(String sourceType) {
        return SourceType.RSS_FEED.name().equals(sourceType);
    }

    /**
     * Convert RSS entry to ContentParsedEvent.
     */
    private ContentParsedEvent convertEntryToEvent(SyndEntry entry, SourceConfigResponse sourceConfig) {
        try {
            String title = entry.getTitle();
            String description = entry.getDescription() != null
                    ? entry.getDescription().getValue()
                    : entry.getContents().isEmpty() ? "" : entry.getContents().get(0).getValue();

            String link = entry.getLink();
            String uri = entry.getUri();
            String entryUrl = (link != null) ? link : (uri != null) ? uri : "";

            // Calculate content hash for deduplication
            String contentHash = calculateHash(sourceConfig.id(), entryUrl, title);

            // Parse published date
            Instant publishedAt = entry.getPublishedDate() != null
                    ? entry.getPublishedDate().toInstant()
                    : entry.getUpdatedDate() != null
                        ? entry.getUpdatedDate().toInstant()
                        : Instant.now();

            // Extract author if available
            String author = entry.getAuthor();
            if (author == null && !entry.getAuthors().isEmpty()) {
                author = entry.getAuthors().get(0).getName();
            }

            // Build metadata
            Map<String, Object> metadata = Map.of(
                    "feedUrl", sourceConfig.url(),
                    "entryUri", entry.getUri(),
                    "entryLink", link,
                    "parsedBy", "RSS_PARSER"
            );

            long processingTimeMs = System.currentTimeMillis();

            return new ContentParsedEvent(
                    contentHash,
                    title,
                    description,
                    sourceConfig.id(),
                    sourceConfig.sourceType(),
                    entryUrl,
                    publishedAt,
                    author,
                    null, // media - can be enhanced later
                    metadata,
                    Instant.now(),
                    processingTimeMs
            );

        } catch (Exception e) {
            log.error("Failed to convert entry to event: {}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * Calculate SHA-256 hash for content deduplication.
     */
    private String calculateHash(String sourceId, String url, String title) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String input = "rss:" + sourceId + ":" + url + ":" + (title != null ? title : "");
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
