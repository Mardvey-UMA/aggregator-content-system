package com.contentagg.vcru.service;

import com.contentagg.common.config.SourceConfig;
import com.contentagg.vcru.client.VcruApiClient;
import com.contentagg.vcru.client.dto.VcruArticle;
import com.contentagg.vcru.client.dto.VcruSubsiteInfo;
import com.contentagg.vcru.client.dto.VcruTimeline;
import com.contentagg.vcru.client.dto.VcruTimelineItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Polls VC.ru API periodically for new articles from a subsite.
 *
 * Key differences from Vcru:
 * - Page-based pagination → Infinite scroll pagination (lastId)
 * - Must call getSubsiteInfo() first to get subsite ID
 * - Timeline uses lastId from previous response
 * - API returns ~12 items per page
 *
 * Lifecycle:
 * 1. Get subsite info (resolve username → ID)
 * 2. Poll timeline API every N seconds
 * 3. Use lastId for pagination
 * 4. Fetch full article data for each entry
 * 5. Process in Virtual Thread
 *
 * Reference: .claude/context/examples/vcru/vc_parser.py lines 174-222
 */
public class SourcePoller implements Runnable {

    private static final Logger log = LoggerFactory.getLogger(SourcePoller.class);
    private static final int PAGE_SIZE = 12;  // VC.ru typically returns 12 items per page

    private final SourceConfig config;
    private final VcruApiClient vcruApiClient;
    private final ArticleProcessor articleProcessor;

    private final AtomicBoolean running = new AtomicBoolean(true);

    public SourcePoller(
            SourceConfig config,
            VcruApiClient vcruApiClient,
            ArticleProcessor articleProcessor) {
        this.config = config;
        this.vcruApiClient = vcruApiClient;
        this.articleProcessor = articleProcessor;
    }

    @Override
    public void run() {
        String threadInfo = Thread.currentThread().toString();
        log.info("SourcePoller started on {}: {} ({})",
                threadInfo, config.getSourceName(), config.getSourceType());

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
            log.info("SourcePoller interrupted: {}", config.getSourceName());
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            log.error("Error in SourcePoller: {}", config.getSourceName(), e);
        }

        log.info("SourcePoller stopped: {}", config.getSourceName());
    }

    /**
     * Poll VC.ru API and process new articles.
     *
     * Steps:
     * 1. Get subsite info (username → ID)
     * 2. Fetch timeline with pagination (lastId)
     * 3. Fetch full article for each entry
     * 4. Process each article
     */
    private void pollAndProcess() {
        try {
            log.debug("Polling source: {} ({})", config.getSourceName(), config.getSourceType());

            // Get subsite URI from config
            String subsiteUri = (String) config.getConfig().get("username");
            if (subsiteUri == null || subsiteUri.isEmpty()) {
                log.error("Missing 'username' in config for source: {}", config.getSourceName());
                return;
            }

            // Get subsite info (resolve username to ID)
            VcruSubsiteInfo subsiteInfo = vcruApiClient.getSubsiteInfo(subsiteUri)
                    .block();

            if (subsiteInfo == null) {
                log.warn("Subsite not found: {}", subsiteUri);
                return;
            }

            log.debug("Resolved subsite {} → ID: {}", subsiteUri, subsiteInfo.id());

            // Determine how many pages to fetch (default: 1)
            Integer maxPages = (Integer) config.getConfig().getOrDefault("maxPages", 1);
            String sorting = (String) config.getConfig().getOrDefault("sorting", "new");

            // Fetch and process articles with pagination
            fetchArticlesWithPagination(subsiteInfo.id(), sorting, maxPages);

        } catch (Exception e) {
            log.error("Error polling source {}: {}", config.getSourceName(), e.getMessage(), e);
        }
    }

    /**
     * Fetch articles with infinite scroll pagination.
     *
     * Uses lastId from timeline for pagination.
     */
    private void fetchArticlesWithPagination(Long subsiteId, String sorting, Integer maxPages) {
        Long lastId = null;
        int articlesProcessed = 0;
        int pagesProcessed = 0;

        while (pagesProcessed < maxPages) {
            try {
                // Fetch timeline
                VcruTimeline timeline = vcruApiClient.getTimeline(subsiteId, sorting, lastId)
                        .block();

                if (timeline == null || timeline.items() == null || timeline.items().isEmpty()) {
                    log.debug("No more items in timeline for subsite {}", subsiteId);
                    break;
                }

                log.debug("Fetched {} items from timeline (page {})", timeline.items().size(), pagesProcessed + 1);

                // Process each item
                for (VcruTimelineItem item : timeline.items()) {
                    // Only process "entry" type (articles)
                    if (!"entry".equals(item.type())) {
                        continue;
                    }

                    if (item.data() == null || item.data().id() == null) {
                        continue;
                    }

                    Long articleId = item.data().id();

                    // Fetch full article
                    VcruArticle article = vcruApiClient.getArticle(articleId)
                            .block();

                    if (article != null) {
                        // Process in current Virtual Thread
                        articleProcessor.process(article, config);
                        articlesProcessed++;
                    }

                    // Update lastId for pagination
                    lastId = articleId;

                    // Rate limiting (0.5-1s between requests)
                    Thread.sleep(500);
                }

                pagesProcessed++;

                // Check if we reached the end (fewer items than page size)
                if (timeline.items().size() < PAGE_SIZE) {
                    log.debug("Reached end of timeline (last page had {} items)", timeline.items().size());
                    break;
                }

            } catch (InterruptedException e) {
                log.warn("Interrupted while fetching articles");
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                log.error("Error fetching articles page {}: {}", pagesProcessed + 1, e.getMessage(), e);
                break;
            }
        }

        log.info("Processed {} articles from {} pages for source: {}",
                articlesProcessed, pagesProcessed, config.getSourceName());
    }

    /**
     * Stop the poller gracefully.
     */
    public void stop() {
        log.info("Stopping SourcePoller: {}", config.getSourceName());
        running.set(false);
    }

    public boolean isRunning() {
        return running.get();
    }
}
