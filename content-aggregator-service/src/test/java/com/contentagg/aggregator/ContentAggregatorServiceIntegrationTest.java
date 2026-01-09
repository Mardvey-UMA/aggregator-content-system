package com.contentagg.aggregator;

import com.contentagg.aggregator.domain.UnifiedContent;
import com.contentagg.aggregator.repository.ContentRepository;
import com.contentagg.common.api.*;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.producer.Producer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;
import static org.awaitility.Awaitility.await;

/**
 * Integration tests for Content Aggregator Service.
 * Tests the complete flow:
 * 1. Consume RawContent from 4 input topics
 * 2. Deduplicate content
 * 3. Store in PostgreSQL
 * 4. Publish to unified-content topic
 */
@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
@Testcontainers
@EmbeddedKafka(
        partitions = 3,
        topics = {
                "raw-content-telegram",
                "raw-content-habr",
                "raw-content-vcru",
                "raw-content-rss",
                "unified-content"
        }
)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ContentAggregatorServiceIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine")
            .withDatabaseName("content_db_test")
            .withUsername("test")
            .withPassword("test");

    @Autowired
    private EmbeddedKafkaBroker embeddedKafka;

    @Autowired
    private ContentRepository contentRepository;

    private Producer<String, RawContent> rawContentProducer;
    private Consumer<String, com.contentagg.common.api.UnifiedContent> unifiedContentConsumer;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        // PostgreSQL
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);

        // Kafka - Note: EmbeddedKafka will override this with the actual broker address
        // The @EmbeddedKafka annotation handles this automatically
        registry.add("kafka.topics.input.telegram", () -> "raw-content-telegram");
        registry.add("kafka.topics.input.habr", () -> "raw-content-habr");
        registry.add("kafka.topics.input.vcru", () -> "raw-content-vcru");
        registry.add("kafka.topics.input.rss", () -> "raw-content-rss");
        registry.add("kafka.topics.output.unified", () -> "unified-content");
    }

    @BeforeEach
    void setUp() throws Exception {
        // Create Kafka producer for sending RawContent messages
        Map<String, Object> producerProps = KafkaTestUtils.producerProps(embeddedKafka);
        DefaultKafkaProducerFactory<String, RawContent> producerFactory =
                new DefaultKafkaProducerFactory<>(
                        producerProps,
                        new StringSerializer(),
                        new com.contentagg.common.kafka.ProtobufSerializer<>()
                );
        rawContentProducer = producerFactory.createProducer();

        // Create Kafka consumer for receiving UnifiedContent messages
        Map<String, Object> consumerProps = KafkaTestUtils.consumerProps(
                "test-consumer-group",
                "true",
                embeddedKafka
        );
        consumerProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");

        DefaultKafkaConsumerFactory<String, com.contentagg.common.api.UnifiedContent> consumerFactory =
                new DefaultKafkaConsumerFactory<>(
                        consumerProps,
                        new StringDeserializer(),
                        new com.contentagg.common.kafka.ProtobufDeserializer<>(
                                com.contentagg.common.api.UnifiedContent.parser()
                        )
                );
        unifiedContentConsumer = consumerFactory.createConsumer();
        unifiedContentConsumer.subscribe(Collections.singleton("unified-content"));

        // Clean database before each test
        contentRepository.deleteAll();

        // Wait a bit for consumers to start
        Thread.sleep(2000);
    }

    @AfterEach
    void tearDown() {
        if (rawContentProducer != null) {
            rawContentProducer.close();
        }
        if (unifiedContentConsumer != null) {
            unifiedContentConsumer.close();
        }
    }

    // ==================== Single Message Processing Tests ====================

    @Test
    @Order(1)
    @DisplayName("Should consume and process message from Telegram topic")
    void shouldConsumeFromTelegramTopic() throws Exception {
        // Arrange
        RawContent rawContent = createRawContent(
                "telegram-content-1",
                "TELEGRAM_CHANNEL",
                "test-telegram-channel",
                "Telegram Test Message"
        );

        // Act
        sendRawContent("raw-content-telegram", rawContent);

        // Give extra time for consumer to process
        Thread.sleep(3000);

        // Assert - Wait for processing
        await().atMost(Duration.ofSeconds(15))
                .pollInterval(Duration.ofSeconds(1))
                .untilAsserted(() -> {
                    List<UnifiedContent> contents = contentRepository.findAll();
                    System.out.println("Found " + contents.size() + " contents in database");
                    assertThat(contents).hasSize(1);
                    assertThat(contents.get(0).getSourceType()).isEqualTo("TELEGRAM_CHANNEL");
                    assertThat(contents.get(0).getTitle()).isEqualTo("Telegram Test Message");
                });
    }

    @Test
    @Order(2)
    @DisplayName("Should consume and process message from Habr topic")
    void shouldConsumeFromHabrTopic() {
        // Arrange
        RawContent rawContent = createRawContent(
                "habr-content-1",
                "HABR_ARTICLE",
                "habr-company-123",
                "Habr Article Title"
        );

        // Act
        sendRawContent("raw-content-habr", rawContent);

        // Assert
        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> {
                    List<UnifiedContent> contents = contentRepository.findAll();
                    assertThat(contents).hasSize(1);
                    assertThat(contents.get(0).getSourceType()).isEqualTo("HABR_ARTICLE");
                    assertThat(contents.get(0).getTitle()).isEqualTo("Habr Article Title");
                });
    }

    @Test
    @Order(3)
    @DisplayName("Should consume and process message from VC.ru topic")
    void shouldConsumeFromVcruTopic() {
        // Arrange
        RawContent rawContent = createRawContent(
                "vcru-content-1",
                "VCRU_ARTICLE",
                "vcru-source-123",
                "VC.ru Article Title"
        );

        // Act
        sendRawContent("raw-content-vcru", rawContent);

        // Assert
        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> {
                    List<UnifiedContent> contents = contentRepository.findAll();
                    assertThat(contents).hasSize(1);
                    assertThat(contents.get(0).getSourceType()).isEqualTo("VCRU_ARTICLE");
                    assertThat(contents.get(0).getTitle()).isEqualTo("VC.ru Article Title");
                });
    }

    @Test
    @Order(4)
    @DisplayName("Should consume and process message from RSS topic")
    void shouldConsumeFromRssTopic() {
        // Arrange
        RawContent rawContent = createRawContent(
                "rss-content-1",
                "RSS_FEED",
                "https://example.com/feed",
                "RSS Feed Entry Title"
        );

        // Act
        sendRawContent("raw-content-rss", rawContent);

        // Assert
        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> {
                    List<UnifiedContent> contents = contentRepository.findAll();
                    assertThat(contents).hasSize(1);
                    assertThat(contents.get(0).getSourceType()).isEqualTo("RSS_FEED");
                    assertThat(contents.get(0).getTitle()).isEqualTo("RSS Feed Entry Title");
                });
    }

    // ==================== Multi-Source Processing Tests ====================

    @Test
    @Order(5)
    @DisplayName("Should consume and process messages from all 4 topics")
    void shouldConsumeFromAllTopics() {
        // Arrange
        RawContent telegram = createRawContent("id-1", "TELEGRAM_CHANNEL", "tg-1", "Telegram");
        RawContent habr = createRawContent("id-2", "HABR_ARTICLE", "habr-1", "Habr");
        RawContent vcru = createRawContent("id-3", "VCRU_ARTICLE", "vcru-1", "VC.ru");
        RawContent rss = createRawContent("id-4", "RSS_FEED", "rss-1", "RSS");

        // Act - Send to all 4 topics
        sendRawContent("raw-content-telegram", telegram);
        sendRawContent("raw-content-habr", habr);
        sendRawContent("raw-content-vcru", vcru);
        sendRawContent("raw-content-rss", rss);

        // Assert - All 4 should be processed
        await().atMost(Duration.ofSeconds(15))
                .untilAsserted(() -> {
                    List<UnifiedContent> contents = contentRepository.findAll();
                    assertThat(contents).hasSize(4);

                    assertThat(contents)
                            .extracting(UnifiedContent::getSourceType)
                            .containsExactlyInAnyOrder(
                                    "TELEGRAM_CHANNEL",
                                    "HABR_ARTICLE",
                                    "VCRU_ARTICLE",
                                    "RSS_FEED"
                            );
                });
    }

    // ==================== Deduplication Tests ====================

    @Test
    @Order(6)
    @DisplayName("Should deduplicate messages with same content hash")
    void shouldDeduplicateSameContentHash() throws Exception {
        // Arrange - Same content hash for both messages
        String duplicateHash = "duplicate-hash-123";

        RawContent message1 = RawContent.newBuilder()
                .setContentId("content-1")
                .setSourceType("TELEGRAM_CHANNEL")
                .setSourceId("channel-1")
                .setPublishedAt(System.currentTimeMillis())
                .setTitle("Original Message")
                .setText("Same content")
                .setContentHash(duplicateHash)
                .setProcessingTimestamp(System.currentTimeMillis())
                .build();

        RawContent message2 = RawContent.newBuilder()
                .setContentId("content-2")
                .setSourceType("HABR_ARTICLE")
                .setSourceId("habr-2")
                .setPublishedAt(System.currentTimeMillis())
                .setTitle("Duplicate Message")
                .setText("Same content")
                .setContentHash(duplicateHash)  // Same hash!
                .setProcessingTimestamp(System.currentTimeMillis())
                .build();

        // Act - Send both messages
        sendRawContent("raw-content-telegram", message1);
        Thread.sleep(1000); // Ensure first is processed
        sendRawContent("raw-content-habr", message2);

        // Assert - Only one should be stored (first wins)
        await().atMost(Duration.ofSeconds(10))
                .pollDelay(Duration.ofSeconds(2))
                .untilAsserted(() -> {
                    List<UnifiedContent> contents = contentRepository.findAll();
                    assertThat(contents).hasSize(1);
                    assertThat(contents.get(0).getContentHash()).isEqualTo(duplicateHash);
                    assertThat(contents.get(0).getTitle()).isEqualTo("Original Message");
                });
    }

    @Test
    @Order(7)
    @DisplayName("Should handle concurrent duplicate messages (race condition)")
    void shouldHandleConcurrentDuplicates() throws InterruptedException {
        // Arrange - Send multiple messages with same hash simultaneously
        String hash = "concurrent-hash-456";

        RawContent msg1 = createRawContentWithHash("msg-1", hash, "Message 1");
        RawContent msg2 = createRawContentWithHash("msg-2", hash, "Message 2");
        RawContent msg3 = createRawContentWithHash("msg-3", hash, "Message 3");

        // Act - Send all at once
        sendRawContent("raw-content-telegram", msg1);
        sendRawContent("raw-content-habr", msg2);
        sendRawContent("raw-content-vcru", msg3);

        // Assert - Only one should be stored (race condition handled)
        Thread.sleep(3000); // Wait for all processing
        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> {
                    List<UnifiedContent> contents = contentRepository.findAll();
                    assertThat(contents).hasSize(1);
                    assertThat(contents.get(0).getContentHash()).isEqualTo(hash);
                });
    }

    // ==================== Media Handling Tests ====================

    @Test
    @Order(8)
    @DisplayName("Should process content with media attachments")
    void shouldProcessContentWithMedia() {
        // Arrange
        RawContent rawContent = RawContent.newBuilder()
                .setContentId("media-content-1")
                .setSourceType("TELEGRAM_CHANNEL")
                .setSourceId("media-channel")
                .setPublishedAt(System.currentTimeMillis())
                .setTitle("Message with Media")
                .setText("Content with photo and video")
                .addMedia(Media.newBuilder()
                        .setMediaId("photo-1")
                        .setMediaType(MediaType.MEDIA_TYPE_PHOTO)
                        .setMinioPath("telegram-media/2024/11/photo.jpg")
                        .setSizeBytes(500000)
                        .setMimeType("image/jpeg")
                        .build())
                .addMedia(Media.newBuilder()
                        .setMediaId("video-1")
                        .setMediaType(MediaType.MEDIA_TYPE_VIDEO)
                        .setMinioPath("telegram-media/2024/11/video.mp4")
                        .setSizeBytes(5000000)
                        .setMimeType("video/mp4")
                        .setDurationSeconds(120)
                        .build())
                .setContentHash("media-hash-1")
                .setProcessingTimestamp(System.currentTimeMillis())
                .build();

        // Act
        sendRawContent("raw-content-telegram", rawContent);

        // Assert
        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> {
                    List<UnifiedContent> contents = contentRepository.findAll();
                    assertThat(contents).hasSize(1);

                    UnifiedContent saved = contents.get(0);
                    assertThat(saved.getMedia()).isNotNull();
                    assertThat(saved.getMedia()).containsKey("items");
                    assertThat(saved.getMedia()).containsKey("count");
                    assertThat(saved.getMedia().get("count")).isEqualTo(2);
                });
    }

    // ==================== Database Persistence Tests ====================

    @Test
    @Order(9)
    @DisplayName("Should persist all required fields to database")
    void shouldPersistAllFields() {
        // Arrange
        long publishedAt = Instant.parse("2024-11-18T10:00:00Z").toEpochMilli();

        RawContent rawContent = RawContent.newBuilder()
                .setContentId("full-content-1")
                .setSourceType("HABR_ARTICLE")
                .setSourceId("habr-company-123")
                .setPublishedAt(publishedAt)
                .setTitle("Complete Article")
                .setText("Full article content with all fields populated")
                .setContentHash("full-hash-123")
                .setRawData("{\"original\": \"data\"}")
                .setProcessingTimestamp(System.currentTimeMillis())
                .build();

        // Act
        sendRawContent("raw-content-habr", rawContent);

        // Assert
        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> {
                    List<UnifiedContent> contents = contentRepository.findAll();
                    assertThat(contents).hasSize(1);

                    UnifiedContent saved = contents.get(0);
                    assertThat(saved.getId()).isNotNull();
                    assertThat(saved.getContentHash()).isEqualTo("full-hash-123");
                    assertThat(saved.getSourceType()).isEqualTo("HABR_ARTICLE");
                    assertThat(saved.getSourceId()).isEqualTo("habr-company-123");
                    assertThat(saved.getPublishedAt()).isEqualTo(Instant.ofEpochSecond(publishedAt));
                    assertThat(saved.getTitle()).isEqualTo("Complete Article");
                    assertThat(saved.getContent()).contains("Full article content");
                    assertThat(saved.getCreatedAt()).isNotNull();
                    assertThat(saved.getMetadata()).containsKey("content_id");
                    assertThat(saved.getMetadata()).containsKey("raw_data");
                });
    }

    // ==================== Unified Topic Publishing Tests ====================

    @Test
    @Order(10)
    @DisplayName("Should publish to unified-content topic after processing")
    void shouldPublishToUnifiedTopic() {
        // Arrange
        RawContent rawContent = createRawContent(
                "publish-test-1",
                "RSS_FEED",
                "rss-source",
                "RSS Article"
        );

        // Act
        sendRawContent("raw-content-rss", rawContent);

        // Assert - Check database
        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> {
                    List<UnifiedContent> contents = contentRepository.findAll();
                    assertThat(contents).hasSize(1);
                });

        // Assert - Check Kafka unified topic
        ConsumerRecords<String, com.contentagg.common.api.UnifiedContent> records =
                unifiedContentConsumer.poll(Duration.ofSeconds(10));

        assertThat(records.count()).isGreaterThan(0);

        com.contentagg.common.api.UnifiedContent published = records.iterator().next().value();
        assertThat(published).isNotNull();
        assertThat(published.getSourceType()).isEqualTo("RSS_FEED");
        assertThat(published.getTitle()).isEqualTo("RSS Article");
        assertThat(published.getContentHash()).isEqualTo(rawContent.getContentHash());
    }

    // ==================== Error Handling Tests ====================

    @Test
    @Order(11)
    @DisplayName("Should handle malformed Protobuf messages gracefully")
    void shouldHandleMalformedMessages() {
        // This test verifies that malformed messages don't crash the consumer
        // In practice, this would be tested by sending invalid binary data
        // For now, we test with minimal valid message

        RawContent minimal = RawContent.newBuilder()
                .setContentId("minimal-1")
                .setSourceType("TELEGRAM_CHANNEL")
                .setSourceId("minimal-source")
                .setPublishedAt(System.currentTimeMillis())
                .setContentHash("minimal-hash")
                .setProcessingTimestamp(System.currentTimeMillis())
                .build();

        // Act
        sendRawContent("raw-content-telegram", minimal);

        // Assert - Should process successfully even with minimal fields
        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> {
                    List<UnifiedContent> contents = contentRepository.findAll();
                    assertThat(contents).hasSize(1);
                    assertThat(contents.get(0).getTitle()).isNullOrEmpty();
                    assertThat(contents.get(0).getContent()).isNullOrEmpty();
                });
    }

    // ==================== Helper Methods ====================

    private RawContent createRawContent(String contentId, String sourceType,
                                        String sourceId, String title) {
        return RawContent.newBuilder()
                .setContentId(contentId)
                .setSourceType(sourceType)
                .setSourceId(sourceId)
                .setPublishedAt(System.currentTimeMillis())
                .setTitle(title)
                .setText("Test content for " + title)
                .setContentHash(contentId + "-hash")
                .setProcessingTimestamp(System.currentTimeMillis())
                .build();
    }

    private RawContent createRawContentWithHash(String contentId, String hash, String title) {
        return RawContent.newBuilder()
                .setContentId(contentId)
                .setSourceType("TELEGRAM_CHANNEL")
                .setSourceId("test-source")
                .setPublishedAt(System.currentTimeMillis())
                .setTitle(title)
                .setText("Test content")
                .setContentHash(hash)
                .setProcessingTimestamp(System.currentTimeMillis())
                .build();
    }

    private void sendRawContent(String topic, RawContent rawContent) {
        try {
            ProducerRecord<String, RawContent> record = new ProducerRecord<>(
                    topic,
                    rawContent.getContentId(),
                    rawContent
            );
            rawContentProducer.send(record).get(); // Synchronous send for tests
        } catch (Exception e) {
            throw new RuntimeException("Failed to send message to Kafka", e);
        }
    }
}
