package com.contentagg.rss.client;

import com.rometools.rome.feed.synd.SyndEntry;
import com.rometools.rome.feed.synd.SyndFeed;
import com.rometools.rome.io.FeedException;
import com.rometools.rome.io.SyndFeedInput;
import com.rometools.rome.io.XmlReader;
import com.contentagg.rss.config.RssProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URL;
import java.net.URLConnection;
import java.util.List;

/**
 * RSS Feed Client using Rome library.
 *
 * Rome (https://rometools.github.io/rome/) handles:
 * - RSS 2.0, RSS 1.0, Atom parsing
 * - Feed validation
 * - XML processing
 * - Entry normalization
 *
 * This is much simpler than Habr's HabrApiClient because:
 * - No authentication required
 * - No rate limiting
 * - Standard feed formats
 * - Library handles all complexity
 *
 * Usage:
 * ```java
 * List<SyndEntry> entries = rssClient.fetchFeed("https://techcrunch.com/feed/");
 * ```
 *
 * Reference: phase-5.md Part 3, .claude/context/examples/rss/rss_feed.py
 */
@Component
public class RssFeedClient {

    private static final Logger log = LoggerFactory.getLogger(RssFeedClient.class);

    private final RssProperties properties;

    public RssFeedClient(RssProperties properties) {
        this.properties = properties;
    }

    /**
     * Fetch and parse RSS/Atom feed.
     *
     * @param feedUrl URL of the RSS/Atom feed
     * @return List of feed entries
     * @throws RssFetchException if feed cannot be fetched or parsed
     */
    public List<SyndEntry> fetchFeed(String feedUrl) {
        log.info("Fetching RSS feed: {}", feedUrl);

        try {
            // Open connection with timeout
            URL url = new URL(feedUrl);
            URLConnection connection = url.openConnection();
            connection.setConnectTimeout(properties.getClient().getConnectionTimeout());
            connection.setReadTimeout(properties.getClient().getTimeout());
            connection.setRequestProperty("User-Agent", properties.getClient().getUserAgent());

            // Parse feed using Rome
            SyndFeedInput input = new SyndFeedInput();
            SyndFeed feed;

            try (XmlReader reader = new XmlReader(connection)) {
                feed = input.build(reader);
            }

            List<SyndEntry> entries = feed.getEntries();

            log.info("Successfully fetched {} entries from feed: {} ({})",
                    entries.size(),
                    feed.getTitle(),
                    feedUrl);

            // Limit entries per poll
            int maxEntries = properties.getClient().getMaxEntriesPerPoll();
            if (entries.size() > maxEntries) {
                log.debug("Limiting entries from {} to {}", entries.size(), maxEntries);
                entries = entries.subList(0, maxEntries);
            }

            return entries;

        } catch (IOException e) {
            log.error("Failed to fetch feed {}: {}", feedUrl, e.getMessage());
            throw new RssFetchException("Network error fetching feed: " + feedUrl, e);

        } catch (FeedException e) {
            log.error("Failed to parse feed {}: {}", feedUrl, e.getMessage());
            throw new RssFetchException("Feed parsing error: " + feedUrl, e);

        } catch (Exception e) {
            log.error("Unexpected error fetching feed {}: {}", feedUrl, e.getMessage(), e);
            throw new RssFetchException("Unexpected error: " + feedUrl, e);
        }
    }

    /**
     * Exception thrown when RSS feed cannot be fetched or parsed.
     */
    public static class RssFetchException extends RuntimeException {
        public RssFetchException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
