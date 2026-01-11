package com.contentagg.habr.client;

import com.contentagg.habr.client.dto.HabrArticle;
import com.contentagg.habr.client.dto.HabrArticleList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;

/**
 * Client for interacting with Habr.com API.
 * 
 * Base URL: https://habr.com/kek/v2
 * 
 * All requests require mandatory parameters:
 * - fl=ru (frontend language)
 * - hl=ru (highlight language)
 * 
 * Reference: .claude/context/examples/habr/habr_parser.py
 */
@Component
public class HabrApiClient {

    private static final Logger log = LoggerFactory.getLogger(HabrApiClient.class);

    private final WebClient webClient;
    private final String flParam;
    private final String hlParam;
    private final Duration timeout;

    public HabrApiClient(
            @Value("${habr.api.base-url}") String baseUrl,
            @Value("${habr.api.timeout}") Duration timeout,
            @Value("${habr.api.params.fl}") String flParam,
            @Value("${habr.api.params.hl}") String hlParam,
            @Value("${habr.html.user-agent}") String userAgent) {
        this.timeout = timeout;
        this.flParam = flParam;
        this.hlParam = hlParam;
        
        this.webClient = WebClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("User-Agent", userAgent)
                .build();
        
        log.info("HabrApiClient initialized with base URL: {}", baseUrl);
    }

    /**
     * Get full article data by ID.
     * 
     * Endpoint: GET /articles/{id}?fl=ru&hl=ru
     * 
     * @param articleId Article ID (e.g., "123456")
     * @return Mono with article data, or empty if not found
     */
    public Mono<HabrArticle> getArticle(String articleId) {
        log.debug("Fetching article: {}", articleId);

        return webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/articles/{id}")
                        .queryParam("fl", flParam)
                        .queryParam("hl", hlParam)
                        .build(articleId))
                .retrieve()
                .bodyToMono(HabrArticle.class)
                .timeout(timeout)
                .retryWhen(Retry.backoff(2, Duration.ofSeconds(1))
                        .filter(this::isRetryableError)
                        .doBeforeRetry(retrySignal -> 
                                log.warn("Retrying article fetch for {}: attempt {}", 
                                        articleId, retrySignal.totalRetries() + 1)))
                .doOnSuccess(article -> {
                    if (article != null) {
                        log.debug("Successfully fetched article: {} - {}", articleId, article.getTitle());
                    }
                })
                .doOnError(error -> log.error("Failed to fetch article {}: {}", 
                        articleId, error.getMessage()))
                .onErrorResume(error -> {
                    if (error instanceof WebClientResponseException webClientError) {
                        if (webClientError.getStatusCode() == HttpStatus.NOT_FOUND) {
                            log.warn("Article not found: {}", articleId);
                            return Mono.empty();
                        }
                    }
                    return Mono.error(new HabrApiException("Failed to fetch article " + articleId, error));
                });
    }

    /**
     * Get articles from a company blog.
     * 
     * Endpoint: GET /companies/{alias}/articles?page={page}&fl=ru&hl=ru
     * 
     * @param companyAlias Company alias (e.g., "yandex")
     * @param page Page number (1-based)
     * @return Mono with list of article IDs
     */
    public Mono<HabrArticleList> getCompanyArticles(String companyAlias, int page) {
        log.debug("Fetching company articles: company={}, page={}", companyAlias, page);

        return webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/companies/{alias}/articles")
                        .queryParam("page", page)
                        .queryParam("fl", flParam)
                        .queryParam("hl", hlParam)
                        .build(companyAlias))
                .retrieve()
                .bodyToMono(HabrArticleList.class)
                .timeout(timeout)
                .retryWhen(Retry.backoff(2, Duration.ofSeconds(1))
                        .filter(this::isRetryableError)
                        .doBeforeRetry(retrySignal -> 
                                log.warn("Retrying company articles fetch for {}: attempt {}", 
                                        companyAlias, retrySignal.totalRetries() + 1)))
                .doOnSuccess(articleList -> {
                    if (articleList != null) {
                        log.debug("Fetched {} articles from company {} (page {})", 
                                articleList.getArticleIds() != null ? articleList.getArticleIds().size() : 0,
                                companyAlias, page);
                    }
                })
                .doOnError(error -> log.error("Failed to fetch company articles for {}: {}", 
                        companyAlias, error.getMessage()))
                .onErrorResume(error -> Mono.error(
                        new HabrApiException("Failed to fetch company articles for " + companyAlias, error)));
    }

    /**
     * Get articles from a user.
     * 
     * Endpoint: GET /articles?user={login}&page={page}&perPage=20&fl=ru&hl=ru
     * 
     * @param userLogin User login/alias
     * @param page Page number (1-based)
     * @return Mono with list of article IDs
     */
    public Mono<HabrArticleList> getUserArticles(String userLogin, int page) {
        log.debug("Fetching user articles: user={}, page={}", userLogin, page);

        return webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/articles")
                        .queryParam("user", userLogin)
                        .queryParam("page", page)
                        .queryParam("perPage", 20)
                        .queryParam("fl", flParam)
                        .queryParam("hl", hlParam)
                        .build())
                .retrieve()
                .bodyToMono(HabrArticleList.class)
                .timeout(timeout)
                .retryWhen(Retry.backoff(2, Duration.ofSeconds(1))
                        .filter(this::isRetryableError)
                        .doBeforeRetry(retrySignal -> 
                                log.warn("Retrying user articles fetch for {}: attempt {}", 
                                        userLogin, retrySignal.totalRetries() + 1)))
                .doOnSuccess(articleList -> {
                    if (articleList != null) {
                        log.debug("Fetched {} articles from user {} (page {})", 
                                articleList.getArticleIds() != null ? articleList.getArticleIds().size() : 0,
                                userLogin, page);
                    }
                })
                .doOnError(error -> log.error("Failed to fetch user articles for {}: {}", 
                        userLogin, error.getMessage()))
                .onErrorResume(error -> Mono.error(
                        new HabrApiException("Failed to fetch user articles for " + userLogin, error)));
    }

    /**
     * Get articles from a hub (topic).
     * 
     * Endpoint: GET /hubs/{alias}/articles?page={page}&fl=ru&hl=ru
     * 
     * @param hubAlias Hub alias (e.g., "java")
     * @param page Page number (1-based)
     * @return Mono with list of article IDs
     */
    public Mono<HabrArticleList> getHubArticles(String hubAlias, int page) {
        log.debug("Fetching hub articles: hub={}, page={}", hubAlias, page);

        return webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/hubs/{alias}/articles")
                        .queryParam("page", page)
                        .queryParam("fl", flParam)
                        .queryParam("hl", hlParam)
                        .build(hubAlias))
                .retrieve()
                .bodyToMono(HabrArticleList.class)
                .timeout(timeout)
                .retryWhen(Retry.backoff(2, Duration.ofSeconds(1))
                        .filter(this::isRetryableError)
                        .doBeforeRetry(retrySignal -> 
                                log.warn("Retrying hub articles fetch for {}: attempt {}", 
                                        hubAlias, retrySignal.totalRetries() + 1)))
                .doOnSuccess(articleList -> {
                    if (articleList != null) {
                        log.debug("Fetched {} articles from hub {} (page {})", 
                                articleList.getArticleIds() != null ? articleList.getArticleIds().size() : 0,
                                hubAlias, page);
                    }
                })
                .doOnError(error -> log.error("Failed to fetch hub articles for {}: {}", 
                        hubAlias, error.getMessage()))
                .onErrorResume(error -> Mono.error(
                        new HabrApiException("Failed to fetch hub articles for " + hubAlias, error)));
    }

    /**
     * Determine if an error is retryable (network issues, 5xx errors)
     */
    private boolean isRetryableError(Throwable error) {
        if (error instanceof WebClientResponseException webClientError) {
            int statusCode = webClientError.getStatusCode().value();
            // Retry on server errors (5xx) but not client errors (4xx)
            return statusCode >= 500 && statusCode < 600;
        }
        // Retry on network errors
        return error instanceof java.net.ConnectException 
                || error instanceof java.util.concurrent.TimeoutException;
    }

    /**
     * Custom exception for Habr API errors
     */
    public static class HabrApiException extends RuntimeException {
        public HabrApiException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
