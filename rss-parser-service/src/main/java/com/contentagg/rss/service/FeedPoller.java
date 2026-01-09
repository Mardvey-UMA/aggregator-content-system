package com.contentagg.rss.service;

import com.contentagg.common.config.SourceConfig;
import com.contentagg.rss.client.RssFeedClient;
import com.rometools.rome.feed.synd.SyndEntry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Polls RSS feeds periodically and processes new entries.
 *
 * Lifecycle:
 * 1. Poll feed every N seconds (from config)
 * 2. Fetch feed entries using Rome library
 * 3. Process each entry in Virtual Thread
 * 4. Sleep until next poll
 *
 * This is SIMPLER than Habr's SourcePoller:
 * - Single feed URL (no company/user/hub variants)
 * - No pagination
 * - No article ID fetching (entries come in one call)
 * - Rome handles all parsing
 *
 * Reference: phase-5.md Task 5.3 (FeedPoller)
 * Template: habr-parser-service/SourcePoller.java
 */
public class FeedPoller implements Runnable {

    private static final Logger log = LoggerFactory.getLogger(FeedPoller.class);

    private final SourceConfig config;
    private final RssFeedClient feedClient;
    private final EntryProcessor entryProcessor;

    private final AtomicBoolean running = new AtomicBoolean(true);

    public FeedPoller(
            SourceConfig config,
            RssFeedClient feedClient,
            EntryProcessor entryProcessor) {
        this.config = config;
        this.feedClient = feedClient;
        this.entryProcessor = entryProcessor;
    }

    @Override
    public void run() {
        String threadInfo = Thread.currentThread().toString();
        log.info("FeedPoller started on {}: {}", threadInfo, config.getSourceName());

        try {
            while (running.get()) {
                pollAndProcess();

                // Sleep based on config (default 5 minutes)
                Integer pollInterval = (Integer) config.getConfig()
                        .getOrDefault("pollInterval", 300);  // seconds
                log.debug("Sleeping for {} seconds before next poll", pollInterval);
                Thread.sleep(pollInterval * 1000L);
            }

        } catch (InterruptedException e) {
            log.info("FeedPoller interrupted: {}", config.getSourceName());
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            log.error("Error in FeedPoller: {}", config.getSourceName(), e);
        }

        log.info("FeedPoller stopped: {}", config.getSourceName());
    }

    /**
     * Poll RSS feed and process entries.
     *
     * Steps:
     * 1. Get feed URL from config
     * 2. Fetch entries using RssFeedClient
     * 3. Process each entry in Virtual Thread
     */
    private void pollAndProcess() {
        try {
            // Get feed URL from config
            String feedUrl = (String) config.getConfig().get("feedUrl");
            if (feedUrl == null || feedUrl.isBlank()) {
                log.error("Missing feedUrl in config for source: {}", config.getSourceName());
                return;
            }

            log.debug("Polling feed: {} ({})", config.getSourceName(), feedUrl);

            // Fetch feed entries
            List<SyndEntry> entries = feedClient.fetchFeed(feedUrl);

            if (entries == null || entries.isEmpty()) {
                log.debug("No entries found for feed: {}", config.getSourceName());
                return;
            }

            log.info("Fetched {} entries from {}", entries.size(), config.getSourceName());

            // Process each entry in Virtual Thread
            for (SyndEntry entry : entries) {
                if (!running.get()) {
                    log.info("Poller stopped, halting entry processing");
                    break;
                }

                // Process in Virtual Thread (non-blocking I/O)
                Thread.startVirtualThread(() -> {
                    try {
                        entryProcessor.process(entry, config);
                    } catch (Exception e) {
                        String entryId = entry.getUri() != null ? entry.getUri() : entry.getLink();
                        log.error("Failed to process entry {}: {}",
                                entryId, e.getMessage(), e);
                    }
                });
            }

        } catch (RssFeedClient.RssFetchException e) {
            log.error("Failed to fetch feed {}: {}",
                    config.getSourceName(), e.getMessage());
        } catch (Exception e) {
            log.error("Failed to poll source {}: {}",
                    config.getSourceName(), e.getMessage(), e);
        }
    }

    public void stop() {
        log.info("Stopping poller: {}", config.getSourceName());
        running.set(false);
    }
}
