package com.contentagg.habr.service;

import com.contentagg.common.config.SourceConfig;
import com.contentagg.habr.client.HabrApiClient;
import com.contentagg.habr.client.dto.HabrArticle;
import com.contentagg.habr.client.dto.HabrArticleList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Polls Habr API periodically for new articles from a source.
 * 
 * Copied from telegram-parser-service/ChannelListener.java
 * 
 * Key differences:
 * - Real-time TDLib updates → Periodic HTTP polling
 * - Message handler → HTTP GET + pagination
 * - Channel-specific → Source type (COMPANY/USER/HUB)
 * 
 * Lifecycle:
 * 1. Poll API every N seconds (configurable)
 * 2. Fetch article IDs
 * 3. Fetch full article data for each ID
 * 4. Process in Virtual Thread
 * 
 * Reference: phase-5.md Task 5.3
 */
public class SourcePoller implements Runnable {

    private static final Logger log = LoggerFactory.getLogger(SourcePoller.class);

    private final SourceConfig config;
    private final HabrApiClient habrApiClient;
    private final ArticleProcessor articleProcessor;

    private final AtomicBoolean running = new AtomicBoolean(true);

    public SourcePoller(
            SourceConfig config,
            HabrApiClient habrApiClient,
            ArticleProcessor articleProcessor) {
        this.config = config;
        this.habrApiClient = habrApiClient;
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
     * Poll Habr API and process new articles.
     * 
     * Steps:
     * 1. Determine source type (COMPANY/USER/HUB)
     * 2. Fetch article IDs from appropriate endpoint
     * 3. Fetch full article data for each ID
     * 4. Process each article in separate Virtual Thread
     */
    private void pollAndProcess() {
        String sourceType = config.getSourceType().name();

        try {
            log.debug("Polling source: {} ({})", config.getSourceName(), sourceType);

            // Fetch article IDs based on source type
            List<String> articleIds = fetchArticleIds(sourceType);

            if (articleIds == null || articleIds.isEmpty()) {
                log.debug("No articles found for source: {}", config.getSourceName());
                return;
            }

            log.info("Fetched {} article IDs from {}", articleIds.size(), config.getSourceName());

            // Fetch and process each article
            for (String articleId : articleIds) {
                if (!running.get()) {
                    log.info("Poller stopped, halting article processing");
                    break;
                }

                processArticle(articleId);
            }

        } catch (Exception e) {
            log.error("Failed to poll source {}: {}", config.getSourceName(), e.getMessage(), e);
        }
    }

    /**
     * Fetch article IDs based on source type.
     * 
     * @param sourceType HABR_COMPANY, HABR_USER, or HABR_HUB
     * @return List of article IDs
     */
    private List<String> fetchArticleIds(String sourceType) {
        return switch (sourceType) {
            case "HABR_COMPANY" -> fetchCompanyArticles();
            case "HABR_USER" -> fetchUserArticles();
            case "HABR_HUB" -> fetchHubArticles();
            default -> {
                log.error("Unknown source type: {}", sourceType);
                yield new ArrayList<>();
            }
        };
    }

    /**
     * Fetch articles from company blog.
     * 
     * Config: { "companyAlias": "yandex" }
     * API: GET /companies/{alias}/articles
     */
    private List<String> fetchCompanyArticles() {
        String companyAlias = (String) config.getConfig().get("companyAlias");
        if (companyAlias == null) {
            log.error("Missing companyAlias in config for source: {}", config.getSourceName());
            return new ArrayList<>();
        }

        try {
            HabrArticleList articleList = habrApiClient
                    .getCompanyArticles(companyAlias, 1)
                    .block();

            if (articleList != null && articleList.getArticleIds() != null) {
                return articleList.getArticleIds();
            }

        } catch (Exception e) {
            log.error("Failed to fetch company articles for {}: {}",
                    companyAlias, e.getMessage(), e);
        }

        return new ArrayList<>();
    }

    /**
     * Fetch articles from user.
     * 
     * Config: { "userAlias": "thedarksideblog10" }
     * API: GET /articles?user={login}
     */
    private List<String> fetchUserArticles() {
        String userAlias = (String) config.getConfig().get("userAlias");
        if (userAlias == null) {
            log.error("Missing userAlias in config for source: {}", config.getSourceName());
            return new ArrayList<>();
        }

        try {
            HabrArticleList articleList = habrApiClient
                    .getUserArticles(userAlias, 1)
                    .block();

            if (articleList != null && articleList.getArticleIds() != null) {
                return articleList.getArticleIds();
            }

        } catch (Exception e) {
            log.error("Failed to fetch user articles for {}: {}",
                    userAlias, e.getMessage(), e);
        }

        return new ArrayList<>();
    }

    /**
     * Fetch articles from hub (topic).
     * 
     * Config: { "hubAlias": "java" }
     * API: GET /hubs/{alias}/articles
     */
    private List<String> fetchHubArticles() {
        String hubAlias = (String) config.getConfig().get("hubAlias");
        if (hubAlias == null) {
            log.error("Missing hubAlias in config for source: {}", config.getSourceName());
            return new ArrayList<>();
        }

        try {
            HabrArticleList articleList = habrApiClient
                    .getHubArticles(hubAlias, 1)
                    .block();

            if (articleList != null && articleList.getArticleIds() != null) {
                return articleList.getArticleIds();
            }

        } catch (Exception e) {
            log.error("Failed to fetch hub articles for {}: {}",
                    hubAlias, e.getMessage(), e);
        }

        return new ArrayList<>();
    }

    /**
     * Fetch full article data and process in Virtual Thread.
     * 
     * @param articleId Article ID to fetch and process
     */
    private void processArticle(String articleId) {
        // Process in separate Virtual Thread (non-blocking I/O)
        Thread.startVirtualThread(() -> {
            try {
                log.debug("Fetching article: {}", articleId);

                HabrArticle article = habrApiClient.getArticle(articleId).block();

                if (article != null) {
                    log.debug("Processing article: {} - {}", articleId, article.getTitle());
                    articleProcessor.process(article, config);
                } else {
                    log.warn("Article not found: {}", articleId);
                }

            } catch (Exception e) {
                log.error("Failed to process article {}: {}", articleId, e.getMessage(), e);
            }
        });
    }

    public void stop() {
        log.info("Stopping poller: {}", config.getSourceName());
        running.set(false);
    }
}
