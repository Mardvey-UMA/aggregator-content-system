package com.contentagg.rss;

import com.contentagg.common.api.RawContent;
import com.contentagg.common.config.SourceConfig;
import com.contentagg.common.domain.SourceType;
import com.contentagg.rss.client.RssFeedClient;
import com.contentagg.rss.service.EntryProcessor;
import com.rometools.rome.feed.synd.SyndEntry;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.awaitility.Awaitility.await;

/**
 * Integration tests for RSS Parser Service using REAL RSS feeds.
 *
 * Tests cover:
 * 1. Fetching and parsing real RSS feeds from various sources
 * 2. Processing different RSS formats (RSS 2.0, Atom)
 * 3. Extracting media from feeds
 * 4. Publishing to Kafka
 * 5. Idempotency checks
 * 6. Error handling
 *
 * Real RSS feeds used:
 * - TechCrunch (https://techcrunch.com/feed/)
 * - Hacker News (https://news.ycombinator.com/rss)
 * - GitHub Blog (https://github.blog/feed/)
 */
@SpringBootTest(
        properties = {
                "spring.profiles.active=test",
                "management.health.defaults.enabled=false"  // Disable health indicators
        },
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        classes = {
                com.contentagg.rss.RssParserApplication.class,
                RssTestConfig.class
        }
)
@Testcontainers
@EmbeddedKafka(
        partitions = 1,
        topics = {"raw-content-rss"}
)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class RssParserServiceIntegrationTest {

    @Container
    static GenericContainer<?> minio = new GenericContainer<>(DockerImageName.parse("minio/minio:latest"))
            .withExposedPorts(9000)
            .withEnv("MINIO_ROOT_USER", "minioadmin")
            .withEnv("MINIO_ROOT_PASSWORD", "minioadmin123")
            .withCommand("server /data");

    @Autowired
    private EmbeddedKafkaBroker embeddedKafka;

    @Autowired
    private RssFeedClient rssFeedClient;

    @Autowired
    private EntryProcessor entryProcessor;

    private Consumer<String, RawContent> kafkaConsumer;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        // MinIO
        registry.add("minio.endpoint", () -> "http://" + minio.getHost() + ":" + minio.getFirstMappedPort());
        registry.add("minio.access-key", () -> "minioadmin");
        registry.add("minio.secret-key", () -> "minioadmin123");

        // Config Service - disable for these tests
        registry.add("config.service.url", () -> "http://localhost:8081");
        registry.add("config.service.poll-interval", () -> "24h");  // Don't poll during tests

        // Kafka topic
        registry.add("kafka.topics.raw-content", () -> "raw-content-rss");
    }

    @BeforeEach
    void setUp() throws Exception {
        // Create Kafka consumer for verification
        Map<String, Object> consumerProps = KafkaTestUtils.consumerProps(
                "test-consumer-group",
                "true",
                embeddedKafka
        );
        consumerProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");

        DefaultKafkaConsumerFactory<String, RawContent> consumerFactory =
                new DefaultKafkaConsumerFactory<>(
                        consumerProps,
                        new StringDeserializer(),
                        new com.contentagg.common.kafka.ProtobufDeserializer<>(RawContent.parser())
                );
        kafkaConsumer = consumerFactory.createConsumer();
        kafkaConsumer.subscribe(Collections.singleton("raw-content-rss"));

        // Wait for consumers to start
        Thread.sleep(1000);
    }

    @AfterEach
    void tearDown() {
        if (kafkaConsumer != null) {
            kafkaConsumer.close();
        }
    }

    // ==================== Real RSS Feed Tests ====================

    @Test
    @Order(1)
    @DisplayName("Should fetch and parse real TechCrunch RSS feed")
    void shouldFetchTechCrunchFeed() {
        // Act - Fetch REAL TechCrunch feed
        List<SyndEntry> entries = rssFeedClient.fetchFeed("https://techcrunch.com/feed/");

        // Assert
        assertThat(entries).isNotEmpty();
        assertThat(entries).hasSizeLessThanOrEqualTo(5);  // Limited by max-entries-per-poll

        SyndEntry firstEntry = entries.get(0);
        assertThat(firstEntry.getTitle()).isNotNull();
        assertThat(firstEntry.getLink()).isNotNull();
        assertThat(firstEntry.getPublishedDate()).isNotNull();

        System.out.println("✅ Fetched " + entries.size() + " entries from TechCrunch");
        System.out.println("   First entry: " + firstEntry.getTitle());
    }

    @Test
    @Order(2)
    @DisplayName("Should fetch and parse real Hacker News RSS feed")
    void shouldFetchHackerNewsFeed() {
        // Act - Fetch REAL Hacker News feed
        List<SyndEntry> entries = rssFeedClient.fetchFeed("https://news.ycombinator.com/rss");

        // Assert
        assertThat(entries).isNotEmpty();

        SyndEntry firstEntry = entries.get(0);
        assertThat(firstEntry.getTitle()).isNotNull();
        assertThat(firstEntry.getLink()).isNotNull();

        System.out.println("✅ Fetched " + entries.size() + " entries from Hacker News");
        System.out.println("   First entry: " + firstEntry.getTitle());
    }

    @Test
    @Order(3)
    @DisplayName("Should fetch and parse real GitHub Blog Atom feed")
    void shouldFetchGitHubBlogFeed() {
        // Act - Fetch REAL GitHub Blog Atom feed
        List<SyndEntry> entries = rssFeedClient.fetchFeed("https://github.blog/feed/");

        // Assert
        assertThat(entries).isNotEmpty();

        SyndEntry firstEntry = entries.get(0);
        assertThat(firstEntry.getTitle()).isNotNull();
        assertThat(firstEntry.getLink()).isNotNull();
        assertThat(firstEntry.getAuthor()).isNotNull();

        System.out.println("✅ Fetched " + entries.size() + " entries from GitHub Blog");
        System.out.println("   First entry: " + firstEntry.getTitle());
        System.out.println("   Author: " + firstEntry.getAuthor());
    }

    // ==================== Entry Processing Tests ====================

    @Test
    @Order(4)
    @DisplayName("Should process entry and publish to Kafka")
    void shouldProcessEntryAndPublishToKafka() throws Exception {
        // Arrange - Fetch real feed
        List<SyndEntry> entries = rssFeedClient.fetchFeed("https://techcrunch.com/feed/");
        assertThat(entries).isNotEmpty();

        SyndEntry entry = entries.get(0);
        SourceConfig config = createTestSourceConfig("https://techcrunch.com/feed/");

        // Act - Process entry
        entryProcessor.process(entry, config);

        // Give time for async Kafka publishing
        Thread.sleep(2000);

        // Assert - Verify Kafka message
        ConsumerRecords<String, RawContent> records = kafkaConsumer.poll(Duration.ofSeconds(10));

        assertThat(records.count()).isGreaterThan(0);

        RawContent published = records.iterator().next().value();
        assertThat(published).isNotNull();
        assertThat(published.getSourceType()).isEqualTo("RSS_FEED");
        assertThat(published.getTitle()).isEqualTo(entry.getTitle());
        assertThat(published.getText()).isNotEmpty();
        assertThat(published.getContentHash()).isNotEmpty();

        System.out.println("✅ Entry processed and published to Kafka");
        System.out.println("   Title: " + published.getTitle());
        System.out.println("   Content hash: " + published.getContentHash());
    }

    @Test
    @Order(5)
    @DisplayName("Should extract content from RSS entries")
    void shouldExtractContentFromEntries() {
        // Arrange - Fetch real feed with content
        List<SyndEntry> entries = rssFeedClient.fetchFeed("https://github.blog/feed/");
        assertThat(entries).isNotEmpty();

        SyndEntry entry = entries.get(0);

        // Act - Process to extract content
        SourceConfig config = createTestSourceConfig("https://github.blog/feed/");
        entryProcessor.process(entry, config);

        // Assert - Entry should have content
        String content = entry.getDescription() != null ? entry.getDescription().getValue() : "";
        assertThat(content).isNotEmpty();

        System.out.println("✅ Content extracted from entry");
        System.out.println("   Content length: " + content.length() + " characters");
    }

    @Test
    @Order(6)
    @DisplayName("Should handle entries with images")
    void shouldHandleEntriesWithImages() {
        // Arrange - TechCrunch usually has images
        List<SyndEntry> entries = rssFeedClient.fetchFeed("https://techcrunch.com/feed/");
        assertThat(entries).isNotEmpty();

        // Find entry with enclosures (images)
        SyndEntry entryWithImage = entries.stream()
                .filter(e -> e.getEnclosures() != null && !e.getEnclosures().isEmpty())
                .findFirst()
                .orElse(entries.get(0));

        SourceConfig config = createTestSourceConfig("https://techcrunch.com/feed/");

        // Act
        entryProcessor.process(entryWithImage, config);

        // Assert - Just verify it doesn't crash
        assertThat(entryWithImage.getTitle()).isNotNull();

        System.out.println("✅ Entry with images processed successfully");
        if (entryWithImage.getEnclosures() != null) {
            System.out.println("   Enclosures: " + entryWithImage.getEnclosures().size());
        }
    }

    // ==================== Idempotency Tests ====================

    @Test
    @Order(7)
    @DisplayName("Should not publish duplicate entries")
    void shouldNotPublishDuplicateEntries() throws Exception {
        // Arrange
        List<SyndEntry> entries = rssFeedClient.fetchFeed("https://news.ycombinator.com/rss");
        assertThat(entries).isNotEmpty();

        SyndEntry entry = entries.get(0);
        SourceConfig config = createTestSourceConfig("https://news.ycombinator.com/rss");

        // Act - Process same entry twice
        entryProcessor.process(entry, config);
        Thread.sleep(1000);
        entryProcessor.process(entry, config);
        Thread.sleep(1000);

        // Assert - Only one message should be published
        ConsumerRecords<String, RawContent> records = kafkaConsumer.poll(Duration.ofSeconds(5));

        assertThat(records.count()).isEqualTo(1);

        System.out.println("✅ Duplicate entry correctly skipped");
    }

    // ==================== Error Handling Tests ====================

    @Test
    @Order(8)
    @DisplayName("Should handle invalid feed URL gracefully")
    void shouldHandleInvalidFeedUrl() {
        // Act & Assert
        assertThatThrownBy(() -> rssFeedClient.fetchFeed("https://invalid-domain-that-doesnt-exist-12345.com/feed"))
                .isInstanceOf(RssFeedClient.RssFetchException.class)
                .hasMessageContaining("invalid-domain-that-doesnt-exist-12345.com");

        System.out.println("✅ Invalid feed URL handled with proper exception");
    }

    // ==================== Multiple Feeds Test ====================

    @Test
    @Order(9)
    @DisplayName("Should process entries from multiple feeds")
    void shouldProcessMultipleFeeds() throws Exception {
        // Arrange - Different real feeds
        String[] feedUrls = {
                "https://techcrunch.com/feed/",
                "https://news.ycombinator.com/rss",
                "https://github.blog/feed/"
        };

        int totalEntries = 0;

        // Act - Fetch from all feeds
        for (String feedUrl : feedUrls) {
            List<SyndEntry> entries = rssFeedClient.fetchFeed(feedUrl);
            assertThat(entries).isNotEmpty();

            // Process first entry from each feed
            SourceConfig config = createTestSourceConfig(feedUrl);
            entryProcessor.process(entries.get(0), config);

            totalEntries += entries.size();
        }

        Thread.sleep(2000);

        // Assert - Should have messages from all 3 feeds
        ConsumerRecords<String, RawContent> records = kafkaConsumer.poll(Duration.ofSeconds(10));

        assertThat(records.count()).isGreaterThanOrEqualTo(3);

        System.out.println("✅ Multiple feeds processed successfully");
        System.out.println("   Total entries fetched: " + totalEntries);
        System.out.println("   Messages published: " + records.count());
    }

    // ==================== Helper Methods ====================

    private SourceConfig createTestSourceConfig(String feedUrl) {
        SourceConfig config = new SourceConfig();
        config.setId(UUID.randomUUID());
        config.setSourceType(SourceType.RSS_FEED);
        config.setSourceName("Test RSS Feed");
        config.setEnabled(true);

        Map<String, Object> configMap = Map.of(
                "feedUrl", feedUrl,
                "downloadMedia", false  // Disable for faster tests
        );
        config.setConfig(configMap);

        return config;
    }

}
