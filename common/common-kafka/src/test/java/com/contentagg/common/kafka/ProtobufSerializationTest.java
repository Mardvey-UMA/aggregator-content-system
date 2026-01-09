package com.contentagg.common.kafka;

import com.contentagg.common.api.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for Protobuf serialization and deserialization in Kafka.
 * Tests the core serialization logic without Kafka infrastructure.
 */
@DisplayName("Protobuf Serialization Tests")
class ProtobufSerializationTest {

    private ProtobufSerializer<RawContent> rawContentSerializer;
    private ProtobufDeserializer<RawContent> rawContentDeserializer;

    private ProtobufSerializer<UnifiedContent> unifiedContentSerializer;
    private ProtobufDeserializer<UnifiedContent> unifiedContentDeserializer;

    @BeforeEach
    void setUp() {
        rawContentSerializer = new ProtobufSerializer<>();
        rawContentDeserializer = new ProtobufDeserializer<>(RawContent.parser());

        unifiedContentSerializer = new ProtobufSerializer<>();
        unifiedContentDeserializer = new ProtobufDeserializer<>(UnifiedContent.parser());
    }

    // ==================== RawContent Tests ====================

    @Test
    @DisplayName("Should serialize and deserialize minimal RawContent")
    void shouldSerializeMinimalRawContent() {
        // Arrange
        RawContent original = RawContent.newBuilder()
                .setContentId("content-123")
                .setSourceType("TELEGRAM_CHANNEL")
                .setSourceId("test-channel")
                .setPublishedAt(System.currentTimeMillis())
                .setText("Test content")
                .setContentHash("hash123")
                .setProcessingTimestamp(System.currentTimeMillis())
                .build();

        // Act
        byte[] serialized = rawContentSerializer.serialize("test-topic", original);
        RawContent deserialized = rawContentDeserializer.deserialize("test-topic", serialized);

        // Assert
        assertThat(serialized).isNotNull();
        assertThat(deserialized).isNotNull();
        assertThat(deserialized.getContentId()).isEqualTo("content-123");
        assertThat(deserialized.getSourceType()).isEqualTo("TELEGRAM_CHANNEL");
        assertThat(deserialized.getSourceId()).isEqualTo("test-channel");
        assertThat(deserialized.getText()).isEqualTo("Test content");
        assertThat(deserialized.getContentHash()).isEqualTo("hash123");
    }

    @Test
    @DisplayName("Should serialize RawContent with all fields populated")
    void shouldSerializeCompleteRawContent() {
        // Arrange
        RawContent original = RawContent.newBuilder()
                .setContentId("content-456")
                .setSourceType("HABR_ARTICLE")
                .setSourceId("habr-source")
                .setPublishedAt(1234567890000L)
                .setTitle("Test Article Title")
                .setText("Full article content with multiple paragraphs")
                .addMedia(Media.newBuilder()
                        .setMediaId("media-1")
                        .setMediaType(MediaType.MEDIA_TYPE_PHOTO)
                        .setMinioPath("habr-media/2024/11/photo.jpg")
                        .setSizeBytes(1024000)
                        .setMimeType("image/jpeg")
                        .setFilename("photo.jpg")
                        .setFileHash("file-hash-123")
                        .build())
                .setRawData("{\"original\": \"data\"}")
                .setContentHash("content-hash-456")
                .setAuthor(Author.newBuilder()
                        .setAuthorId("author-123")
                        .setDisplayName("John Doe")
                        .setUsername("johndoe")
                        .setAuthorType(AuthorType.AUTHOR_TYPE_USER)
                        .setProfileUrl("https://example.com/johndoe")
                        .setVerified(true)
                        .build())
                .putMetadata("category", "technology")
                .putMetadata("tags", "java,spring,kafka")
                .setUrl("https://habr.com/article/123")
                .setLanguage("ru")
                .setProcessingTimestamp(1234567890500L)
                .build();

        // Act
        byte[] serialized = rawContentSerializer.serialize("raw-content-habr", original);
        RawContent deserialized = rawContentDeserializer.deserialize("raw-content-habr", serialized);

        // Assert
        assertThat(deserialized).isNotNull();
        assertThat(deserialized.getContentId()).isEqualTo("content-456");
        assertThat(deserialized.getTitle()).isEqualTo("Test Article Title");
        assertThat(deserialized.getText()).contains("Full article content");
        assertThat(deserialized.getMediaCount()).isEqualTo(1);
        assertThat(deserialized.getMedia(0).getMediaType()).isEqualTo(MediaType.MEDIA_TYPE_PHOTO);
        assertThat(deserialized.getMedia(0).getMinioPath()).isEqualTo("habr-media/2024/11/photo.jpg");
        assertThat(deserialized.getAuthor().getDisplayName()).isEqualTo("John Doe");
        assertThat(deserialized.getAuthor().getVerified()).isTrue();
        assertThat(deserialized.getMetadataMap()).containsEntry("category", "technology");
        assertThat(deserialized.getUrl()).isEqualTo("https://habr.com/article/123");
        assertThat(deserialized.getLanguage()).isEqualTo("ru");
    }

    @Test
    @DisplayName("Should serialize RawContent with multiple media attachments")
    void shouldSerializeRawContentWithMultipleMedia() {
        // Arrange
        RawContent original = RawContent.newBuilder()
                .setContentId("content-789")
                .setSourceType("TELEGRAM_CHANNEL")
                .setSourceId("media-channel")
                .setPublishedAt(System.currentTimeMillis())
                .setText("Post with multiple media")
                .addMedia(Media.newBuilder()
                        .setMediaId("photo-1")
                        .setMediaType(MediaType.MEDIA_TYPE_PHOTO)
                        .setMinioPath("telegram-media/photos/1.jpg")
                        .setSizeBytes(500000)
                        .setMimeType("image/jpeg")
                        .build())
                .addMedia(Media.newBuilder()
                        .setMediaId("video-1")
                        .setMediaType(MediaType.MEDIA_TYPE_VIDEO)
                        .setMinioPath("telegram-media/videos/1.mp4")
                        .setSizeBytes(5000000)
                        .setMimeType("video/mp4")
                        .setDurationSeconds(120)
                        .setDimensions(MediaDimensions.newBuilder()
                                .setWidth(1920)
                                .setHeight(1080)
                                .build())
                        .build())
                .addMedia(Media.newBuilder()
                        .setMediaId("doc-1")
                        .setMediaType(MediaType.MEDIA_TYPE_DOCUMENT)
                        .setMinioPath("telegram-media/docs/file.pdf")
                        .setSizeBytes(2000000)
                        .setMimeType("application/pdf")
                        .setFilename("document.pdf")
                        .build())
                .setContentHash("multi-media-hash")
                .setProcessingTimestamp(System.currentTimeMillis())
                .build();

        // Act
        byte[] serialized = rawContentSerializer.serialize("raw-content-telegram", original);
        RawContent deserialized = rawContentDeserializer.deserialize("raw-content-telegram", serialized);

        // Assert
        assertThat(deserialized.getMediaCount()).isEqualTo(3);
        assertThat(deserialized.getMedia(0).getMediaType()).isEqualTo(MediaType.MEDIA_TYPE_PHOTO);
        assertThat(deserialized.getMedia(1).getMediaType()).isEqualTo(MediaType.MEDIA_TYPE_VIDEO);
        assertThat(deserialized.getMedia(1).getDurationSeconds()).isEqualTo(120);
        assertThat(deserialized.getMedia(1).getDimensions().getWidth()).isEqualTo(1920);
        assertThat(deserialized.getMedia(2).getMediaType()).isEqualTo(MediaType.MEDIA_TYPE_DOCUMENT);
        assertThat(deserialized.getMedia(2).getFilename()).isEqualTo("document.pdf");
    }

    @Test
    @DisplayName("Should handle null RawContent serialization")
    void shouldHandleNullRawContentSerialization() {
        // Act
        byte[] serialized = rawContentSerializer.serialize("test-topic", null);

        // Assert
        assertThat(serialized).isNull();
    }

    @Test
    @DisplayName("Should handle null RawContent deserialization")
    void shouldHandleNullRawContentDeserialization() {
        // Act
        RawContent deserialized = rawContentDeserializer.deserialize("test-topic", null);

        // Assert
        assertThat(deserialized).isNull();
    }

    @Test
    @DisplayName("Should maintain RawContent data integrity in round-trip")
    void shouldMaintainRawContentDataIntegrityInRoundTrip() {
        // Arrange
        RawContent original = createCompleteRawContent();

        // Act - Multiple round trips
        byte[] serialized1 = rawContentSerializer.serialize("topic", original);
        RawContent deserialized1 = rawContentDeserializer.deserialize("topic", serialized1);

        byte[] serialized2 = rawContentSerializer.serialize("topic", deserialized1);
        RawContent deserialized2 = rawContentDeserializer.deserialize("topic", serialized2);

        // Assert - Data should be identical after multiple round trips
        assertThat(serialized1).isEqualTo(serialized2);
        assertThat(deserialized1).isEqualTo(deserialized2);
        assertThat(deserialized2.getContentId()).isEqualTo(original.getContentId());
        assertThat(deserialized2.getTitle()).isEqualTo(original.getTitle());
        assertThat(deserialized2.getText()).isEqualTo(original.getText());
    }

    // ==================== UnifiedContent Tests ====================

    @Test
    @DisplayName("Should serialize and deserialize minimal UnifiedContent")
    void shouldSerializeMinimalUnifiedContent() {
        // Arrange
        UnifiedContent original = UnifiedContent.newBuilder()
                .setId("unified-123")
                .setContentHash("hash-abc")
                .setSourceType("RSS_FEED")
                .setSourceId("rss-source")
                .setPublishedAt(System.currentTimeMillis())
                .setTitle("RSS Article")
                .setContent("Article content")
                .setCreatedAt(System.currentTimeMillis())
                .setStatus(ContentStatus.CONTENT_STATUS_ACTIVE)
                .build();

        // Act
        byte[] serialized = unifiedContentSerializer.serialize("unified-content", original);
        UnifiedContent deserialized = unifiedContentDeserializer.deserialize("unified-content", serialized);

        // Assert
        assertThat(serialized).isNotNull();
        assertThat(deserialized).isNotNull();
        assertThat(deserialized.getId()).isEqualTo("unified-123");
        assertThat(deserialized.getContentHash()).isEqualTo("hash-abc");
        assertThat(deserialized.getSourceType()).isEqualTo("RSS_FEED");
        assertThat(deserialized.getTitle()).isEqualTo("RSS Article");
        assertThat(deserialized.getContent()).isEqualTo("Article content");
        assertThat(deserialized.getStatus()).isEqualTo(ContentStatus.CONTENT_STATUS_ACTIVE);
    }

    @Test
    @DisplayName("Should serialize UnifiedContent with all fields populated")
    void shouldSerializeCompleteUnifiedContent() {
        // Arrange
        UnifiedContent original = UnifiedContent.newBuilder()
                .setId("unified-456")
                .setContentHash("complete-hash-456")
                .setSourceType("VCRU_ARTICLE")
                .setSourceId("vcru-123")
                .setPublishedAt(1234567890000L)
                .setTitle("Complete VC.ru Article")
                .setContent("Full article content with detailed information")
                .addMedia(Media.newBuilder()
                        .setMediaId("unified-media-1")
                        .setMediaType(MediaType.MEDIA_TYPE_PHOTO)
                        .setMinioPath("vcru-media/image.jpg")
                        .setSizeBytes(750000)
                        .build())
                .putMetadata("views", "1000")
                .putMetadata("rating", "4.5")
                .setCreatedAt(1234567891000L)
                .setAuthor(Author.newBuilder()
                        .setAuthorId("vcru-author")
                        .setDisplayName("VC.ru Author")
                        .setAuthorType(AuthorType.AUTHOR_TYPE_COMPANY)
                        .build())
                .setUrl("https://vc.ru/article/123")
                .setLanguage("ru")
                .addTags("technology")
                .addTags("business")
                .addTags("startup")
                .setStatus(ContentStatus.CONTENT_STATUS_ACTIVE)
                .setStats(ContentStats.newBuilder()
                        .setViews(1000)
                        .setLikes(50)
                        .setComments(25)
                        .setShares(10)
                        .setLastUpdated(System.currentTimeMillis())
                        .build())
                .build();

        // Act
        byte[] serialized = unifiedContentSerializer.serialize("unified-content", original);
        UnifiedContent deserialized = unifiedContentDeserializer.deserialize("unified-content", serialized);

        // Assert
        assertThat(deserialized).isNotNull();
        assertThat(deserialized.getId()).isEqualTo("unified-456");
        assertThat(deserialized.getTitle()).isEqualTo("Complete VC.ru Article");
        assertThat(deserialized.getMediaCount()).isEqualTo(1);
        assertThat(deserialized.getMetadataMap()).containsEntry("views", "1000");
        assertThat(deserialized.getAuthor().getAuthorType()).isEqualTo(AuthorType.AUTHOR_TYPE_COMPANY);
        assertThat(deserialized.getTagsList()).containsExactly("technology", "business", "startup");
        assertThat(deserialized.getStatus()).isEqualTo(ContentStatus.CONTENT_STATUS_ACTIVE);
        assertThat(deserialized.getStats().getViews()).isEqualTo(1000);
        assertThat(deserialized.getStats().getLikes()).isEqualTo(50);
    }

    @Test
    @DisplayName("Should handle null UnifiedContent serialization")
    void shouldHandleNullUnifiedContentSerialization() {
        // Act
        byte[] serialized = unifiedContentSerializer.serialize("test-topic", null);

        // Assert
        assertThat(serialized).isNull();
    }

    @Test
    @DisplayName("Should handle null UnifiedContent deserialization")
    void shouldHandleNullUnifiedContentDeserialization() {
        // Act
        UnifiedContent deserialized = unifiedContentDeserializer.deserialize("test-topic", null);

        // Assert
        assertThat(deserialized).isNull();
    }

    @Test
    @DisplayName("Should maintain UnifiedContent data integrity in round-trip")
    void shouldMaintainUnifiedContentDataIntegrityInRoundTrip() {
        // Arrange
        UnifiedContent original = createCompleteUnifiedContent();

        // Act - Multiple round trips
        byte[] serialized1 = unifiedContentSerializer.serialize("unified-content", original);
        UnifiedContent deserialized1 = unifiedContentDeserializer.deserialize("unified-content", serialized1);

        byte[] serialized2 = unifiedContentSerializer.serialize("unified-content", deserialized1);
        UnifiedContent deserialized2 = unifiedContentDeserializer.deserialize("unified-content", serialized2);

        // Assert - Data should be identical after multiple round trips
        assertThat(serialized1).isEqualTo(serialized2);
        assertThat(deserialized1).isEqualTo(deserialized2);
        assertThat(deserialized2.getId()).isEqualTo(original.getId());
        assertThat(deserialized2.getContentHash()).isEqualTo(original.getContentHash());
        assertThat(deserialized2.getContent()).isEqualTo(original.getContent());
    }

    // ==================== Error Handling Tests ====================

    @Test
    @DisplayName("Should throw exception when deserializing corrupted data")
    void shouldThrowExceptionForCorruptedData() {
        // Arrange
        byte[] corruptedData = new byte[]{1, 2, 3, 4, 5}; // Invalid Protobuf data

        // Act & Assert
        assertThatThrownBy(() -> rawContentDeserializer.deserialize("test-topic", corruptedData))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Failed to deserialize Protobuf message");
    }

    @Test
    @DisplayName("Should handle empty byte array deserialization as empty message")
    void shouldHandleEmptyByteArray() {
        // Arrange
        byte[] emptyData = new byte[0];

        // Act
        RawContent deserialized = rawContentDeserializer.deserialize("test-topic", emptyData);

        // Assert - Empty byte array deserializes to default Protobuf message
        assertThat(deserialized).isNotNull();
        assertThat(deserialized.getContentId()).isEmpty();
        assertThat(deserialized.getSourceType()).isEmpty();
        assertThat(deserialized.getText()).isEmpty();
    }

    // ==================== Size and Performance Tests ====================

    @Test
    @DisplayName("Should handle large RawContent messages")
    void shouldHandleLargeRawContent() {
        // Arrange - Create large content
        StringBuilder largeText = new StringBuilder();
        for (int i = 0; i < 10000; i++) {
            largeText.append("This is line ").append(i).append(" of large content. ");
        }

        RawContent original = RawContent.newBuilder()
                .setContentId("large-content")
                .setSourceType("RSS_FEED")
                .setSourceId("large-source")
                .setPublishedAt(System.currentTimeMillis())
                .setText(largeText.toString())
                .setContentHash("large-hash")
                .setProcessingTimestamp(System.currentTimeMillis())
                .build();

        // Act
        byte[] serialized = rawContentSerializer.serialize("test-topic", original);
        RawContent deserialized = rawContentDeserializer.deserialize("test-topic", serialized);

        // Assert
        assertThat(serialized).isNotNull();
        assertThat(serialized.length).isGreaterThan(100000); // Expect large size
        assertThat(deserialized.getText()).hasSize(largeText.length());
        assertThat(deserialized.getText()).isEqualTo(largeText.toString());
    }

    @Test
    @DisplayName("Should efficiently serialize messages with many metadata fields")
    void shouldHandleManyMetadataFields() {
        // Arrange
        RawContent.Builder builder = RawContent.newBuilder()
                .setContentId("metadata-heavy")
                .setSourceType("HABR_ARTICLE")
                .setSourceId("metadata-source")
                .setPublishedAt(System.currentTimeMillis())
                .setText("Content with lots of metadata")
                .setContentHash("metadata-hash")
                .setProcessingTimestamp(System.currentTimeMillis());

        // Add 100 metadata entries
        for (int i = 0; i < 100; i++) {
            builder.putMetadata("key" + i, "value" + i);
        }

        RawContent original = builder.build();

        // Act
        byte[] serialized = rawContentSerializer.serialize("test-topic", original);
        RawContent deserialized = rawContentDeserializer.deserialize("test-topic", serialized);

        // Assert
        assertThat(deserialized.getMetadataMap()).hasSize(100);
        assertThat(deserialized.getMetadataMap()).containsEntry("key0", "value0");
        assertThat(deserialized.getMetadataMap()).containsEntry("key99", "value99");
    }

    // ==================== Helper Methods ====================

    private RawContent createCompleteRawContent() {
        return RawContent.newBuilder()
                .setContentId("complete-content-123")
                .setSourceType("TELEGRAM_CHANNEL")
                .setSourceId("complete-channel")
                .setPublishedAt(1234567890000L)
                .setTitle("Complete Test Title")
                .setText("Complete test content with all fields")
                .addMedia(Media.newBuilder()
                        .setMediaId("media-complete")
                        .setMediaType(MediaType.MEDIA_TYPE_PHOTO)
                        .setMinioPath("test/media.jpg")
                        .setSizeBytes(1000)
                        .build())
                .setRawData("{\"test\": \"data\"}")
                .setContentHash("complete-hash")
                .setAuthor(Author.newBuilder()
                        .setAuthorId("author-complete")
                        .setDisplayName("Test Author")
                        .setAuthorType(AuthorType.AUTHOR_TYPE_USER)
                        .build())
                .putMetadata("test", "value")
                .setUrl("https://example.com/test")
                .setLanguage("en")
                .setProcessingTimestamp(1234567890500L)
                .build();
    }

    private UnifiedContent createCompleteUnifiedContent() {
        return UnifiedContent.newBuilder()
                .setId("complete-unified-123")
                .setContentHash("complete-unified-hash")
                .setSourceType("HABR_ARTICLE")
                .setSourceId("complete-habr")
                .setPublishedAt(1234567890000L)
                .setTitle("Complete Unified Title")
                .setContent("Complete unified content")
                .addMedia(Media.newBuilder()
                        .setMediaId("unified-media")
                        .setMediaType(MediaType.MEDIA_TYPE_PHOTO)
                        .setMinioPath("unified/media.jpg")
                        .build())
                .putMetadata("unified", "test")
                .setCreatedAt(1234567891000L)
                .setAuthor(Author.newBuilder()
                        .setAuthorId("unified-author")
                        .setDisplayName("Unified Author")
                        .build())
                .setUrl("https://example.com/unified")
                .setLanguage("en")
                .addTags("test")
                .setStatus(ContentStatus.CONTENT_STATUS_ACTIVE)
                .setStats(ContentStats.newBuilder()
                        .setViews(100)
                        .setLikes(10)
                        .build())
                .build();
    }
}
