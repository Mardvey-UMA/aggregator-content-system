package com.contentagg.common.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.*;

/**
 * Client for fetching parser source configurations from the Config Service.
 * <p>
 * Features:
 * - Scheduled polling every N seconds (configurable)
 * - In-memory caching with Caffeine (TTL-based)
 * - Retry logic with exponential backoff (Resilience4j)
 * - Circuit breaker for fault tolerance
 * - Change detection with listener callbacks
 * - Virtual Threads for non-blocking polling
 * - Graceful shutdown support
 * <p>
 * Thread Safety: This class is thread-safe and can be used concurrently.
 * <p>
 * Example usage:
 * <pre>
 * ConfigClientProperties properties = ConfigClientProperties.builder()
 *     .configServiceUrl("http://localhost:8081")
 *     .sourceType(SourceType.TELEGRAM_CHANNEL)
 *     .pollInterval(Duration.ofSeconds(30))
 *     .build();
 *
 * ConfigClient client = new ConfigClient(properties);
 *
 * // Get current configs
 * List&lt;SourceConfig&gt; configs = client.getConfigs();
 *
 * // Listen for changes
 * client.addChangeListener(newConfigs -> {
 *     log.info("Config changed, restarting parsers");
 *     restartParsers(newConfigs);
 * });
 *
 * // Shutdown gracefully
 * client.shutdown();
 * </pre>
 */
public class ConfigClient implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(ConfigClient.class);
    private static final String CACHE_KEY = "source_configs";

    private final ConfigClientProperties properties;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final Cache<String, List<SourceConfig>> cache;
    private final CircuitBreaker circuitBreaker;
    private final Retry retry;
    private final ScheduledExecutorService scheduler;
    private final ExecutorService listenerExecutor;
    private final List<ConfigChangeListener> changeListeners;
    private volatile List<SourceConfig> lastKnownConfig;
    private volatile boolean running;

    /**
     * Constructs a new ConfigClient with the given properties.
     *
     * @param properties configuration properties
     * @throws IllegalArgumentException if properties are invalid
     */
    public ConfigClient(ConfigClientProperties properties) {
        if (properties == null) {
            throw new IllegalArgumentException("properties cannot be null");
        }
        properties.validate();

        this.properties = properties;
        this.restTemplate = createRestTemplate();
        this.objectMapper = createObjectMapper();
        this.cache = createCache();
        this.circuitBreaker = createCircuitBreaker();
        this.retry = createRetry();
        this.scheduler = createScheduler();
        this.listenerExecutor = Executors.newVirtualThreadPerTaskExecutor();
        this.changeListeners = new CopyOnWriteArrayList<>();
        this.lastKnownConfig = new ArrayList<>();
        this.running = true;

        startPolling();

        log.info("ConfigClient initialized for sourceType={}, pollInterval={}, configServiceUrl={}",
                properties.getSourceType(), properties.getPollInterval(), properties.getConfigServiceUrl());
    }

    /**
     * Retrieves the current source configurations.
     * Returns cached values if available and fresh, otherwise fetches from Config Service.
     *
     * @return list of source configurations, never null but may be empty
     * @throws ConfigClientException if fetch fails and no cached value is available
     */
    public List<SourceConfig> getConfigs() {
        List<SourceConfig> cached = cache.getIfPresent(CACHE_KEY);
        if (cached != null) {
            log.debug("Returning cached configs for sourceType={}", properties.getSourceType());
            return new ArrayList<>(cached);
        }

        log.debug("Cache miss, fetching from Config Service");
        return fetchConfigs();
    }

    /**
     * Adds a listener to be notified when configuration changes.
     * Listeners are invoked asynchronously on virtual threads.
     *
     * @param listener the change listener, must not be null
     */
    public void addChangeListener(ConfigChangeListener listener) {
        if (listener == null) {
            throw new IllegalArgumentException("listener cannot be null");
        }
        changeListeners.add(listener);
        log.debug("Added change listener, total listeners: {}", changeListeners.size());
    }

    /**
     * Removes a previously registered change listener.
     *
     * @param listener the listener to remove
     * @return true if the listener was removed, false if it wasn't registered
     */
    public boolean removeChangeListener(ConfigChangeListener listener) {
        boolean removed = changeListeners.remove(listener);
        if (removed) {
            log.debug("Removed change listener, remaining listeners: {}", changeListeners.size());
        }
        return removed;
    }

    /**
     * Shuts down the Config Client gracefully.
     * Stops polling, clears cache, and waits for ongoing operations to complete.
     */
    public void shutdown() {
        if (!running) {
            log.warn("ConfigClient already shut down");
            return;
        }

        log.info("Shutting down ConfigClient");
        running = false;

        shutdownExecutor(scheduler, "scheduler", 5);
        shutdownExecutor(listenerExecutor, "listener-executor", 3);

        cache.invalidateAll();
        changeListeners.clear();

        log.info("ConfigClient shut down successfully");
    }

    @Override
    public void close() {
        shutdown();
    }

    /**
     * Returns the circuit breaker state for monitoring purposes.
     *
     * @return circuit breaker state
     */
    public CircuitBreaker.State getCircuitBreakerState() {
        return circuitBreaker.getState();
    }

    /**
     * Forces an immediate config fetch, bypassing the cache.
     * Useful for manual refresh scenarios.
     *
     * @return the fetched configurations
     * @throws ConfigClientException if fetch fails
     */
    public List<SourceConfig> refreshConfigs() {
        log.info("Manual refresh requested");
        cache.invalidate(CACHE_KEY);
        return fetchConfigs();
    }

    // Private helper methods

    private RestTemplate createRestTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) properties.getHttpConnectTimeout().toMillis());
        factory.setReadTimeout((int) properties.getHttpReadTimeout().toMillis());
        return new RestTemplate(factory);
    }

    private ObjectMapper createObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        return mapper;
    }

    private Cache<String, List<SourceConfig>> createCache() {
        return Caffeine.newBuilder()
                .expireAfterWrite(properties.getCacheTtl())
                .maximumSize(10)
                .recordStats()
                .build();
    }

    private CircuitBreaker createCircuitBreaker() {
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                .slidingWindowSize(10)
                .failureRateThreshold(properties.getCircuitBreakerFailureThreshold())
                .waitDurationInOpenState(properties.getCircuitBreakerWaitDuration())
                .permittedNumberOfCallsInHalfOpenState(3)
                .automaticTransitionFromOpenToHalfOpenEnabled(true)
                .recordExceptions(IOException.class, ResourceAccessException.class, RestClientException.class)
                .ignoreExceptions(HttpClientErrorException.NotFound.class, IllegalArgumentException.class)
                .build();

        CircuitBreaker cb = CircuitBreaker.of("config-service-" + properties.getSourceType(), config);

        cb.getEventPublisher()
                .onStateTransition(event -> log.warn("Circuit breaker state transition: {}", event))
                .onError(event -> log.error("Circuit breaker recorded error: {}", event.getThrowable().getMessage()));

        return cb;
    }

    private Retry createRetry() {
        RetryConfig config = RetryConfig.custom()
                .maxAttempts(properties.getMaxRetryAttempts())
                .waitDuration(properties.getRetryBackoff())
                .retryExceptions(IOException.class, ResourceAccessException.class, RestClientException.class)
                .ignoreExceptions(HttpClientErrorException.class)
                .build();

        Retry r = Retry.of("config-service-retry-" + properties.getSourceType(), config);

        r.getEventPublisher()
                .onRetry(event -> log.warn("Retry attempt {} after failure: {}",
                        event.getNumberOfRetryAttempts(), event.getLastThrowable().getMessage()));

        return r;
    }

    private ScheduledExecutorService createScheduler() {
        ThreadFactory threadFactory = Thread.ofVirtual()
                .name("config-client-poller-" + properties.getSourceType() + "-", 0)
                .uncaughtExceptionHandler((t, e) -> log.error("Uncaught exception in poller thread", e))
                .factory();

        return Executors.newScheduledThreadPool(1, threadFactory);
    }

    private void startPolling() {
        long intervalSeconds = properties.getPollInterval().toSeconds();
        log.info("Starting config polling every {} seconds", intervalSeconds);

        scheduler.scheduleAtFixedRate(
                this::pollAndNotify,
                0,
                intervalSeconds,
                TimeUnit.SECONDS
        );
    }

    private void pollAndNotify() {
        if (!running) {
            return;
        }

        try {
            List<SourceConfig> newConfig = fetchConfigs();

            if (hasConfigChanged(lastKnownConfig, newConfig)) {
                log.info("Configuration changed, notifying {} listeners", changeListeners.size());
                lastKnownConfig = new ArrayList<>(newConfig);
                notifyListeners(newConfig);
            } else {
                log.debug("Configuration unchanged");
            }
        } catch (Exception e) {
            log.error("Error polling config: {}", e.getMessage(), e);
        }
    }

    private boolean hasConfigChanged(List<SourceConfig> oldConfig, List<SourceConfig> newConfig) {
        if (oldConfig.size() != newConfig.size()) {
            return true;
        }

        // Deep comparison including updatedAt timestamps
        for (int i = 0; i < oldConfig.size(); i++) {
            if (!oldConfig.get(i).equals(newConfig.get(i))) {
                return true;
            }
        }

        return false;
    }

    private void notifyListeners(List<SourceConfig> newConfig) {
        List<SourceConfig> immutableConfig = List.copyOf(newConfig);

        for (ConfigChangeListener listener : changeListeners) {
            listenerExecutor.submit(() -> {
                try {
                    listener.onConfigChanged(immutableConfig);
                } catch (Exception e) {
                    log.error("Error in change listener", e);
                }
            });
        }
    }

    private List<SourceConfig> fetchConfigs() {
        String url = buildFetchUrl();
        log.debug("Fetching configs from: {}", url);

        try {
            List<SourceConfig> configs = circuitBreaker.executeSupplier(
                    () -> retry.executeSupplier(() -> doFetch(url))
            );

            cache.put(CACHE_KEY, configs);
            log.info("Fetched {} configs for sourceType={}", configs.size(), properties.getSourceType());

            return new ArrayList<>(configs);

        } catch (Exception e) {
            log.error("Failed to fetch configs after retries: {}", e.getMessage());

            // Fallback to stale cache
            List<SourceConfig> cached = cache.getIfPresent(CACHE_KEY);
            if (cached != null) {
                log.warn("Returning stale cached config as fallback");
                return new ArrayList<>(cached);
            }

            throw new ConfigClientException("Failed to fetch configuration and no cached value available", e);
        }
    }

    private List<SourceConfig> doFetch(String url) {
        try {
            SourceConfig[] response = restTemplate.getForObject(url, SourceConfig[].class);

            if (response == null) {
                log.warn("Received null response from Config Service");
                return List.of();
            }

            return Arrays.asList(response);

        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                log.warn("Config Service endpoint not found: {}", url);
                return List.of();
            }
            // 4xx errors should not be retried
            throw new ConfigClientException("HTTP client error: " + e.getStatusCode(), e);
        } catch (ResourceAccessException e) {
            // Network errors should be retried - throw original exception
            throw e;
        } catch (RestClientException e) {
            // Server errors and other REST client exceptions should be retried - throw original
            throw e;
        }
    }

    private String buildFetchUrl() {
        String baseUrl = properties.getConfigServiceUrl().replaceAll("/$", "");
        return String.format("%s/api/v1/sources/by-type/%s?enabledOnly=true",
                baseUrl, properties.getSourceType());
    }

    private void shutdownExecutor(ExecutorService executor, String name, int timeoutSeconds) {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(timeoutSeconds, TimeUnit.SECONDS)) {
                log.warn("{} did not terminate in {} seconds, forcing shutdown", name, timeoutSeconds);
                executor.shutdownNow();

                if (!executor.awaitTermination(2, TimeUnit.SECONDS)) {
                    log.error("{} did not terminate after forced shutdown", name);
                }
            } else {
                log.debug("{} terminated successfully", name);
            }
        } catch (InterruptedException e) {
            log.warn("{} shutdown interrupted, forcing shutdown", name);
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
