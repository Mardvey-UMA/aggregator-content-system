package com.contentagg.configservice.service;

import com.contentagg.configservice.domain.Source;
import com.contentagg.common.domain.SourceType;
import com.contentagg.configservice.repository.SourceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Testcontainers
class SourceServiceIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine")
        .withDatabaseName("testdb")
        .withUsername("test")
        .withPassword("test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private SourceService sourceService;

    @Autowired
    private SourceRepository repository;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
    }

    @Test
    void shouldCreateSource() {
        Source source = createTestSource("Test Channel", SourceType.TELEGRAM_CHANNEL);

        Source created = sourceService.createSource(source);

        assertThat(created.getId()).isNotNull();
        assertThat(created.getSourceName()).isEqualTo("Test Channel");
        assertThat(created.getEnabled()).isTrue();
    }

    @Test
    void shouldGetEnabledSources() {
        Source enabled = createTestSource("Enabled", SourceType.TELEGRAM_CHANNEL);
        enabled.setEnabled(true);
        sourceService.createSource(enabled);

        Source disabled = createTestSource("Disabled", SourceType.HABR_COMPANY);
        disabled.setEnabled(false);
        sourceService.createSource(disabled);

        List<Source> sources = sourceService.getEnabledSources();

        assertThat(sources).hasSize(1);
        assertThat(sources.get(0).getSourceName()).isEqualTo("Enabled");
    }

    @Test
    void shouldSoftDeleteSource() {
        Source source = sourceService.createSource(
            createTestSource("To Delete", SourceType.RSS_FEED));

        sourceService.deleteSource(source.getId());

        assertThat(sourceService.getSourceById(source.getId())).isEmpty();

        Source deleted = repository.findById(source.getId()).orElseThrow();
        assertThat(deleted.isDeleted()).isTrue();
    }

    @Test
    void shouldGetSourceById() {
        Source source = sourceService.createSource(
            createTestSource("Test Source", SourceType.VCRU_NEWS));

        var retrieved = sourceService.getSourceById(source.getId());

        assertThat(retrieved).isPresent();
        assertThat(retrieved.get().getSourceName()).isEqualTo("Test Source");
    }

    @Test
    void shouldReturnEmptyForDeletedSource() {
        Source source = sourceService.createSource(
            createTestSource("Deleted Source", SourceType.HABR_USER));

        sourceService.deleteSource(source.getId());

        assertThat(sourceService.getSourceById(source.getId())).isEmpty();
    }

    @Test
    void shouldGetSourcesByType() {
        sourceService.createSource(createTestSource("Telegram 1", SourceType.TELEGRAM_CHANNEL));
        sourceService.createSource(createTestSource("Telegram 2", SourceType.TELEGRAM_CHANNEL));
        sourceService.createSource(createTestSource("Habr", SourceType.HABR_COMPANY));

        List<Source> telegramSources = sourceService.getSourcesByType(SourceType.TELEGRAM_CHANNEL);

        assertThat(telegramSources).hasSize(2);
        assertThat(telegramSources).allMatch(s -> s.getSourceType() == SourceType.TELEGRAM_CHANNEL);
    }

    @Test
    void shouldGetEnabledSourcesByType() {
        Source enabled = createTestSource("Enabled RSS", SourceType.RSS_FEED);
        enabled.setEnabled(true);
        sourceService.createSource(enabled);

        Source disabled = createTestSource("Disabled RSS", SourceType.RSS_FEED);
        disabled.setEnabled(false);
        sourceService.createSource(disabled);

        List<Source> sources = sourceService.getEnabledSourcesByType(SourceType.RSS_FEED);

        assertThat(sources).hasSize(1);
        assertThat(sources.get(0).getSourceName()).isEqualTo("Enabled RSS");
    }

    @Test
    void shouldUpdateSource() {
        Source source = sourceService.createSource(
            createTestSource("Original Name", SourceType.HABR_HUB));

        Source update = new Source();
        update.setSourceType(SourceType.HABR_HUB);
        update.setSourceName("Updated Name");
        update.setEnabled(false);
        Map<String, Object> newConfig = new HashMap<>();
        newConfig.put("key", "newValue");
        update.setConfig(newConfig);

        Source updated = sourceService.updateSource(source.getId(), update);

        assertThat(updated.getSourceName()).isEqualTo("Updated Name");
        assertThat(updated.getEnabled()).isFalse();
        assertThat(updated.getConfig()).containsEntry("key", "newValue");
        assertThat(updated.getUpdatedAt()).isAfter(updated.getCreatedAt());
    }

    @Test
    void shouldThrowExceptionWhenSourceNotFound() {
        assertThat(sourceService.getSourceById(java.util.UUID.randomUUID())).isEmpty();

        assertThatThrownBy(() ->
            sourceService.deleteSource(java.util.UUID.randomUUID())
        ).isInstanceOf(SourceNotFoundException.class)
         .hasMessageContaining("Source not found");
    }

    @Test
    void shouldThrowExceptionForEmptyConfig() {
        Source source = new Source();
        source.setSourceType(SourceType.TELEGRAM_CHANNEL);
        source.setSourceName("Invalid Source");
        source.setEnabled(true);
        source.setConfig(new HashMap<>());

        assertThatThrownBy(() ->
            sourceService.createSource(source)
        ).isInstanceOf(InvalidSourceConfigException.class)
         .hasMessageContaining("Source config cannot be empty");
    }

    @Test
    void shouldThrowExceptionForNullConfig() {
        Source source = new Source();
        source.setSourceType(SourceType.TELEGRAM_CHANNEL);
        source.setSourceName("Invalid Source");
        source.setEnabled(true);
        source.setConfig(null);

        assertThatThrownBy(() ->
            sourceService.createSource(source)
        ).isInstanceOf(InvalidSourceConfigException.class)
         .hasMessageContaining("Source config cannot be empty");
    }

    @Test
    void shouldGetAllSources() {
        sourceService.createSource(createTestSource("Source 1", SourceType.TELEGRAM_CHANNEL));
        sourceService.createSource(createTestSource("Source 2", SourceType.HABR_COMPANY));
        sourceService.createSource(createTestSource("Source 3", SourceType.RSS_FEED));

        List<Source> allSources = sourceService.getAllSources();

        assertThat(allSources).hasSize(3);
    }

    @Test
    void shouldNotIncludeDeletedInAllSources() {
        Source source1 = sourceService.createSource(createTestSource("Source 1", SourceType.TELEGRAM_CHANNEL));
        sourceService.createSource(createTestSource("Source 2", SourceType.HABR_COMPANY));

        sourceService.deleteSource(source1.getId());

        List<Source> allSources = sourceService.getAllSources();

        assertThat(allSources).hasSize(1);
        assertThat(allSources.get(0).getSourceName()).isEqualTo("Source 2");
    }

    private Source createTestSource(String name, SourceType type) {
        Source source = new Source();
        source.setSourceName(name);
        source.setSourceType(type);
        source.setEnabled(true);

        Map<String, Object> config = new HashMap<>();
        config.put("url", "https://example.com");
        source.setConfig(config);

        return source;
    }
}
