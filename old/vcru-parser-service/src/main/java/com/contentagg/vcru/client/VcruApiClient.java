package com.contentagg.vcru.client;

import com.contentagg.vcru.client.dto.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;

/**
 * Client for interacting with VC.ru hidden API.
 *
 * Base URL: https://api.vc.ru
 * API Versions: v1.9, v2.7, v2.8
 *
 * Key endpoints:
 * - GET /v2.7/subsite - Get user/company info
 * - GET /v2.8/timeline - Get article list (infinite scroll pagination)
 * - GET /v1.9/entry/{id} - Get full article content
 *
 * Reference: .claude/context/examples/vcru/vc_parser.py
 */
@Component
public class VcruApiClient {

    private static final Logger log = LoggerFactory.getLogger(VcruApiClient.class);

    private final WebClient webClient;
    private final Duration timeout;

    public VcruApiClient(
            @Value("${vcru.api.base-url}") String baseUrl,
            @Value("${vcru.api.timeout}") Duration timeout,
            @Value("${vcru.html.user-agent}") String userAgent) {
        this.timeout = timeout;

        this.webClient = WebClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("User-Agent", userAgent)
                .defaultHeader("Accept", "application/json")
                .build();

        log.info("VcruApiClient initialized with base URL: {}", baseUrl);
    }

    /**
     * Get subsite (user/company) information.
     *
     * Endpoint: GET /v2.7/subsite?uri={username}&markdown=false
     *
     * @param subsiteUri Username or company URI (e.g., "artem")
     * @return Mono with subsite info, or empty if not found
     */
    public Mono<VcruSubsiteInfo> getSubsiteInfo(String subsiteUri) {
        log.debug("Fetching subsite info: {}", subsiteUri);

        return webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/v2.7/subsite")
                        .queryParam("uri", subsiteUri)
                        .queryParam("markdown", "false")
                        .build())
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<VcruApiResponse<VcruSubsiteInfo>>() {})
                .timeout(timeout)
                .retryWhen(Retry.backoff(2, Duration.ofSeconds(1))
                        .filter(this::isRetryableError)
                        .doBeforeRetry(retrySignal ->
                                log.warn("Retrying subsite info fetch for {}: attempt {}",
                                        subsiteUri, retrySignal.totalRetries() + 1)))
                .map(VcruApiResponse::result)
                .doOnSuccess(info -> {
                    if (info != null) {
                        log.debug("Successfully fetched subsite: {} - ID: {}", subsiteUri, info.id());
                    }
                })
                .doOnError(error -> log.error("Failed to fetch subsite {}: {}",
                        subsiteUri, error.getMessage()))
                .onErrorResume(error -> {
                    if (error instanceof WebClientResponseException webClientError) {
                        if (webClientError.getStatusCode() == HttpStatus.NOT_FOUND) {
                            log.warn("Subsite not found: {}", subsiteUri);
                            return Mono.empty();
                        }
                    }
                    return Mono.error(new VcruApiException("Failed to fetch subsite " + subsiteUri, error));
                });
    }

    /**
     * Get timeline (article list) for a subsite.
     *
     * Endpoint: GET /v2.8/timeline?subsitesIds={id}&sorting=new&lastId={lastId}&markdown=false
     *
     * Uses infinite scroll pagination via lastId parameter.
     *
     * @param subsiteId Subsite ID from getSubsiteInfo()
     * @param sorting Sort order: "new", "hotness", "day", "week", "month"
     * @param lastId Last article ID for pagination (null for first page)
     * @return Mono with timeline data
     */
    public Mono<VcruTimeline> getTimeline(Long subsiteId, String sorting, Long lastId) {
        log.debug("Fetching timeline: subsiteId={}, sorting={}, lastId={}", subsiteId, sorting, lastId);

        return webClient.get()
                .uri(uriBuilder -> {
                    var builder = uriBuilder
                            .path("/v2.8/timeline")
                            .queryParam("subsitesIds", subsiteId)
                            .queryParam("sorting", sorting)
                            .queryParam("markdown", "false");

                    if (lastId != null) {
                        builder.queryParam("lastId", lastId);
                    }

                    return builder.build();
                })
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<VcruApiResponse<VcruTimeline>>() {})
                .timeout(timeout)
                .retryWhen(Retry.backoff(2, Duration.ofSeconds(1))
                        .filter(this::isRetryableError)
                        .doBeforeRetry(retrySignal ->
                                log.warn("Retrying timeline fetch for subsite {}: attempt {}",
                                        subsiteId, retrySignal.totalRetries() + 1)))
                .map(VcruApiResponse::result)
                .doOnSuccess(timeline -> {
                    if (timeline != null) {
                        log.debug("Fetched {} items from timeline (subsite {})",
                                timeline.items() != null ? timeline.items().size() : 0, subsiteId);
                    }
                })
                .doOnError(error -> log.error("Failed to fetch timeline for subsite {}: {}",
                        subsiteId, error.getMessage()))
                .onErrorResume(error -> Mono.error(
                        new VcruApiException("Failed to fetch timeline for subsite " + subsiteId, error)));
    }

    /**
     * Get full article content with blocks.
     *
     * Endpoint: GET /v1.9/entry/{article_id}
     *
     * @param articleId Article ID
     * @return Mono with article data, or empty if not found
     */
    public Mono<VcruArticle> getArticle(Long articleId) {
        log.debug("Fetching article: {}", articleId);

        return webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/v1.9/entry/{id}")
                        .build(articleId))
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<VcruApiResponse<VcruArticle>>() {})
                .timeout(timeout)
                .retryWhen(Retry.backoff(2, Duration.ofSeconds(1))
                        .filter(this::isRetryableError)
                        .doBeforeRetry(retrySignal ->
                                log.warn("Retrying article fetch for {}: attempt {}",
                                        articleId, retrySignal.totalRetries() + 1)))
                .map(VcruApiResponse::result)
                .doOnSuccess(article -> {
                    if (article != null) {
                        log.debug("Successfully fetched article: {} - {}", articleId, article.title());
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
                    return Mono.error(new VcruApiException("Failed to fetch article " + articleId, error));
                });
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
     * Custom exception for VC.ru API errors
     */
    public static class VcruApiException extends RuntimeException {
        public VcruApiException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
