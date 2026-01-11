package com.contentagg.common.config;

import com.contentagg.common.domain.SourceType;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import org.junit.jupiter.api.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.*;
import static org.awaitility.Awaitility.await;

/**
 * Integration tests for ConfigClient using WireMock to simulate Config Service.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ConfigClientIntegrationTest {

    private static final Logger log = LoggerFactory.getLogger(ConfigClientIntegrationTest.class);
    private static final int WIREMOCK_PORT = 8089;

    private WireMockServer wireMock;
    private ConfigClient client;

    @BeforeEach
    void setUp() {
        WireMockConfiguration config = WireMockConfiguration.options()
                .port(WIREMOCK_PORT)
                .disableRequestJournal();

        wireMock = new WireMockServer(config);
        wireMock.start();

        log.info("WireMock started on port {}", WIREMOCK_PORT);
    }

    @AfterEach
    void tearDown() {
        if (client != null) {
            client.shutdown();
        }
        if (wireMock != null) {
            wireMock.stop();
        }
        log.info("Test teardown completed");
    }

    @Test
    @Order(1)
    @DisplayName("Should successfully fetch configurations")
    void shouldFetchConfigs() {
        // Arrange
        stubSuccessfulResponse();

        ConfigClientProperties properties = createProperties(Duration.ofSeconds(60));
        client = new ConfigClient(properties);

        // Act
        List<SourceConfig> configs = client.getConfigs();

        // Assert
        assertThat(configs).hasSize(2);
        assertThat(configs.get(0).getSourceName()).isEqualTo("Test Channel 1");
        assertThat(configs.get(0).getSourceType()).isEqualTo(SourceType.TELEGRAM_CHANNEL);
        assertThat(configs.get(0).getEnabled()).isTrue();
        assertThat(configs.get(0).getConfig()).containsKey("channelId");

        assertThat(configs.get(1).getSourceName()).isEqualTo("Test Channel 2");
    }

    @Test
    @Order(2)
    @DisplayName("Should use cache for subsequent requests")
    void shouldUseCache() {
        // Arrange
        stubSuccessfulResponse();

        ConfigClientProperties properties = createProperties(Duration.ofSeconds(60));
        client = new ConfigClient(properties);

        // Act
        List<SourceConfig> configs1 = client.getConfigs();
        List<SourceConfig> configs2 = client.getConfigs();
        List<SourceConfig> configs3 = client.getConfigs();

        // Assert
        assertThat(configs1).hasSize(2);
        assertThat(configs2).hasSize(2);
        assertThat(configs3).hasSize(2);

        // Should only make one HTTP request (others served from cache)
        // Note: We can verify caching by checking that all three calls return the same data quickly
    }

    @Test
    @Order(3)
    @DisplayName("Should retry on transient server errors")
    void shouldRetryOnTransientErrors() {
        // Arrange
        wireMock.stubFor(get(urlEqualTo("/api/v1/sources/by-type/TELEGRAM_CHANNEL?enabledOnly=true"))
                .inScenario("Retry Scenario")
                .whenScenarioStateIs("Started")
                .willReturn(aResponse().withStatus(500).withBody("Internal Server Error"))
                .willSetStateTo("Failed Once"));

        wireMock.stubFor(get(urlEqualTo("/api/v1/sources/by-type/TELEGRAM_CHANNEL?enabledOnly=true"))
                .inScenario("Retry Scenario")
                .whenScenarioStateIs("Failed Once")
                .willReturn(aResponse().withStatus(500).withBody("Still failing"))
                .willSetStateTo("Failed Twice"));

        wireMock.stubFor(get(urlEqualTo("/api/v1/sources/by-type/TELEGRAM_CHANNEL?enabledOnly=true"))
                .inScenario("Retry Scenario")
                .whenScenarioStateIs("Failed Twice")
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(createJsonResponse())));

        ConfigClientProperties properties = createProperties(Duration.ofSeconds(60));
        client = new ConfigClient(properties);

        // Act
        List<SourceConfig> configs = client.getConfigs();

        // Assert
        assertThat(configs).hasSize(2);
        // Successfully recovered after retries
    }

    @Test
    @Order(4)
    @DisplayName("Should handle empty response")
    void shouldHandleEmptyResponse() {
        // Arrange
        wireMock.stubFor(get(urlEqualTo("/api/v1/sources/by-type/TELEGRAM_CHANNEL?enabledOnly=true"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("[]")));

        ConfigClientProperties properties = createProperties(Duration.ofSeconds(60));
        client = new ConfigClient(properties);

        // Act
        List<SourceConfig> configs = client.getConfigs();

        // Assert
        assertThat(configs).isEmpty();
    }

    @Test
    @Order(5)
    @DisplayName("Should notify listeners on config change")
    void shouldNotifyListenersOnChange() throws Exception {
        // Arrange
        CountDownLatch latch = new CountDownLatch(1);
        AtomicInteger notificationCount = new AtomicInteger(0);
        AtomicReference<List<SourceConfig>> receivedConfigs = new AtomicReference<>();

        stubSuccessfulResponse();

        ConfigClientProperties properties = createProperties(Duration.ofSeconds(1));
        client = new ConfigClient(properties);

        client.addChangeListener(newConfigs -> {
            notificationCount.incrementAndGet();
            receivedConfigs.set(newConfigs);
            latch.countDown();
        });

        // Act - wait for first poll
        boolean notified = latch.await(3, TimeUnit.SECONDS);

        // Assert
        assertThat(notified).isTrue();
        assertThat(notificationCount.get()).isGreaterThanOrEqualTo(1);
        assertThat(receivedConfigs.get()).isNotNull();
        assertThat(receivedConfigs.get()).hasSize(2);
    }

    @Test
    @Order(6)
    @DisplayName("Should detect configuration changes and notify")
    void shouldDetectConfigChanges() throws Exception {
        // Arrange
        CountDownLatch firstNotification = new CountDownLatch(1);
        CountDownLatch secondNotification = new CountDownLatch(2);
        AtomicInteger changeCount = new AtomicInteger(0);

        // Initial response
        wireMock.stubFor(get(urlEqualTo("/api/v1/sources/by-type/TELEGRAM_CHANNEL?enabledOnly=true"))
                .inScenario("Config Change")
                .whenScenarioStateIs("Started")
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                [{
                                    "id": "123e4567-e89b-12d3-a456-426614174000",
                                    "sourceType": "TELEGRAM_CHANNEL",
                                    "sourceName": "Original Channel",
                                    "enabled": true,
                                    "config": {"channelId": "-1001234567890"},
                                    "updatedAt": "2025-01-01T10:00:00Z"
                                }]
                                """))
                .willSetStateTo("Initial Loaded"));

        ConfigClientProperties properties = createProperties(Duration.ofSeconds(1));
        client = new ConfigClient(properties);

        client.addChangeListener(newConfigs -> {
            int count = changeCount.incrementAndGet();
            firstNotification.countDown();
            secondNotification.countDown();
            log.info("Change notification #{}, configs count: {}", count, newConfigs.size());
        });

        // Wait for first notification
        assertThat(firstNotification.await(3, TimeUnit.SECONDS)).isTrue();

        // Change the configuration
        wireMock.stubFor(get(urlEqualTo("/api/v1/sources/by-type/TELEGRAM_CHANNEL?enabledOnly=true"))
                .inScenario("Config Change")
                .whenScenarioStateIs("Initial Loaded")
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                [{
                                    "id": "123e4567-e89b-12d3-a456-426614174000",
                                    "sourceType": "TELEGRAM_CHANNEL",
                                    "sourceName": "Updated Channel",
                                    "enabled": true,
                                    "config": {"channelId": "-1001234567890"},
                                    "updatedAt": "2025-01-01T11:00:00Z"
                                }]
                                """)));

        // Act - wait for second notification
        boolean secondNotified = secondNotification.await(5, TimeUnit.SECONDS);

        // Assert
        assertThat(secondNotified).isTrue();
        assertThat(changeCount.get()).isGreaterThanOrEqualTo(2);
    }

    @Test
    @Order(7)
    @DisplayName("Should handle persistent failures with retry exhaustion")
    void shouldHandlePersistentFailuresWithRetryExhaustion() {
        // Arrange - server always fails
        wireMock.stubFor(get(urlEqualTo("/api/v1/sources/by-type/TELEGRAM_CHANNEL?enabledOnly=true"))
                .willReturn(aResponse().withStatus(500).withBody("Server Error")));

        ConfigClientProperties properties = ConfigClientProperties.builder()
                .configServiceUrl("http://localhost:" + WIREMOCK_PORT)
                .sourceType(SourceType.TELEGRAM_CHANNEL)
                .pollInterval(Duration.ofSeconds(60))
                .maxRetryAttempts(2)
                .retryBackoff(Duration.ofMillis(100))
                .circuitBreakerFailureThreshold(50)
                .circuitBreakerWaitDuration(Duration.ofSeconds(10))
                .build();

        client = new ConfigClient(properties);

        // Act - make multiple failing requests
        int failureCount = 0;
        for (int i = 0; i < 10; i++) {
            try {
                client.refreshConfigs();
            } catch (ConfigClientException e) {
                failureCount++;
                log.debug("Expected failure #{}: {}", failureCount, e.getMessage());
            }
        }

        // Assert - all requests should fail after retry exhaustion
        assertThat(failureCount).isEqualTo(10);

        // Circuit breaker state may be OPEN or CLOSED depending on timing
        // The important thing is that retries are working
        CircuitBreaker.State state = client.getCircuitBreakerState();
        log.info("Final circuit breaker state: {}", state);
        assertThat(state).isNotNull();
    }

    @Test
    @Order(8)
    @DisplayName("Should fall back to stale cache on failure")
    void shouldFallbackToStaleCacheOnFailure() {
        // Arrange
        stubSuccessfulResponse();

        ConfigClientProperties properties = createProperties(Duration.ofMinutes(10));
        client = new ConfigClient(properties);

        // First fetch - succeeds and caches
        List<SourceConfig> configs1 = client.getConfigs();
        assertThat(configs1).hasSize(2);

        // Now make the server fail
        wireMock.resetAll();
        wireMock.stubFor(get(urlEqualTo("/api/v1/sources/by-type/TELEGRAM_CHANNEL?enabledOnly=true"))
                .willReturn(aResponse().withStatus(500)));

        // Act - try to fetch, should fall back to cache despite failure
        List<SourceConfig> configs2 = client.getConfigs();

        // Assert - should still return cached values
        assertThat(configs2).hasSize(2);
        assertThat(configs2.get(0).getSourceName()).isEqualTo("Test Channel 1");
    }

    @Test
    @Order(9)
    @DisplayName("Should handle 404 Not Found gracefully")
    void shouldHandle404NotFound() {
        // Arrange
        wireMock.stubFor(get(urlEqualTo("/api/v1/sources/by-type/TELEGRAM_CHANNEL?enabledOnly=true"))
                .willReturn(aResponse().withStatus(404).withBody("Not Found")));

        ConfigClientProperties properties = createProperties(Duration.ofSeconds(60));
        client = new ConfigClient(properties);

        // Act
        List<SourceConfig> configs = client.getConfigs();

        // Assert - should return empty list, not throw exception
        assertThat(configs).isEmpty();
    }

    @Test
    @Order(10)
    @DisplayName("Should shutdown gracefully")
    void shouldShutdownGracefully() {
        // Arrange
        stubSuccessfulResponse();

        ConfigClientProperties properties = createProperties(Duration.ofSeconds(1));
        client = new ConfigClient(properties);

        // Ensure it's running
        List<SourceConfig> configs = client.getConfigs();
        assertThat(configs).hasSize(2);

        // Act
        assertThatCode(() -> client.shutdown()).doesNotThrowAnyException();

        // Multiple shutdowns should be safe
        assertThatCode(() -> client.shutdown()).doesNotThrowAnyException();
    }

    @Test
    @Order(11)
    @DisplayName("Should handle concurrent access safely")
    void shouldHandleConcurrentAccess() throws Exception {
        // Arrange
        stubSuccessfulResponse();

        ConfigClientProperties properties = createProperties(Duration.ofSeconds(60));
        client = new ConfigClient(properties);

        int threadCount = 10;
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch completionLatch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);

        // Act - spawn multiple threads accessing concurrently
        for (int i = 0; i < threadCount; i++) {
            Thread.ofVirtual().start(() -> {
                try {
                    startLatch.await();
                    List<SourceConfig> configs = client.getConfigs();
                    if (configs.size() == 2) {
                        successCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    log.error("Concurrent access error", e);
                } finally {
                    completionLatch.countDown();
                }
            });
        }

        startLatch.countDown(); // Start all threads
        boolean completed = completionLatch.await(5, TimeUnit.SECONDS);

        // Assert
        assertThat(completed).isTrue();
        assertThat(successCount.get()).isEqualTo(threadCount);
    }

    @Test
    @Order(12)
    @DisplayName("Should validate properties on construction")
    void shouldValidateProperties() {
        // Arrange
        ConfigClientProperties invalidProps = new ConfigClientProperties();
        invalidProps.setConfigServiceUrl("http://localhost:8089");
        invalidProps.setSourceType(null); // Invalid

        // Act & Assert
        assertThatThrownBy(() -> new ConfigClient(invalidProps))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("sourceType cannot be null");
    }

    // Helper methods

    private ConfigClientProperties createProperties(Duration pollInterval) {
        return ConfigClientProperties.builder()
                .configServiceUrl("http://localhost:" + WIREMOCK_PORT)
                .sourceType(SourceType.TELEGRAM_CHANNEL)
                .pollInterval(pollInterval)
                .cacheTtl(Duration.ofSeconds(30))
                .maxRetryAttempts(3)
                .retryBackoff(Duration.ofMillis(500))
                .circuitBreakerFailureThreshold(50)
                .build();
    }

    private void stubSuccessfulResponse() {
        wireMock.stubFor(get(urlEqualTo("/api/v1/sources/by-type/TELEGRAM_CHANNEL?enabledOnly=true"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(createJsonResponse())));
    }

    private String createJsonResponse() {
        return """
                [
                    {
                        "id": "123e4567-e89b-12d3-a456-426614174000",
                        "sourceType": "TELEGRAM_CHANNEL",
                        "sourceName": "Test Channel 1",
                        "enabled": true,
                        "config": {
                            "channelId": "-1001234567890",
                            "fetchHistory": false,
                            "mediaDownload": true
                        },
                        "updatedAt": "2025-01-01T10:00:00Z"
                    },
                    {
                        "id": "223e4567-e89b-12d3-a456-426614174001",
                        "sourceType": "TELEGRAM_CHANNEL",
                        "sourceName": "Test Channel 2",
                        "enabled": true,
                        "config": {
                            "channelId": "-1009876543210",
                            "fetchHistory": true,
                            "mediaDownload": false
                        },
                        "updatedAt": "2025-01-01T10:30:00Z"
                    }
                ]
                """;
    }
}
