package com.contentagg.configservice.repository;

import com.contentagg.configservice.domain.Source;
import com.contentagg.common.domain.SourceType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class SourceRepositoryTest {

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
    private SourceRepository repository;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
    }

    @Test
    void shouldFindAllActive() {
        Source active = createAndSaveSource("Active", SourceType.TELEGRAM_CHANNEL);

        Source deleted = createAndSaveSource("Deleted", SourceType.HABR_COMPANY);
        deleted.markDeleted();
        repository.save(deleted);

        List<Source> activeSources = repository.findAllActive();

        assertThat(activeSources).hasSize(1);
        assertThat(activeSources.get(0).getSourceName()).isEqualTo("Active");
    }

    @Test
    void shouldFindAllEnabled() {
        Source enabled = createAndSaveSource("Enabled", SourceType.TELEGRAM_CHANNEL);
        enabled.setEnabled(true);
        repository.save(enabled);

        Source disabled = createAndSaveSource("Disabled", SourceType.HABR_COMPANY);
        disabled.setEnabled(false);
        repository.save(disabled);

        List<Source> enabledSources = repository.findAllEnabled();

        assertThat(enabledSources).hasSize(1);
        assertThat(enabledSources.get(0).getSourceName()).isEqualTo("Enabled");
    }

    @Test
    void shouldFindBySourceType() {
        createAndSaveSource("Telegram 1", SourceType.TELEGRAM_CHANNEL);
        createAndSaveSource("Telegram 2", SourceType.TELEGRAM_CHANNEL);
        createAndSaveSource("Habr", SourceType.HABR_COMPANY);

        List<Source> telegramSources = repository.findBySourceType(SourceType.TELEGRAM_CHANNEL);

        assertThat(telegramSources).hasSize(2);
        assertThat(telegramSources).allMatch(s -> s.getSourceType() == SourceType.TELEGRAM_CHANNEL);
    }

    @Test
    void shouldFindBySourceTypeAndEnabled() {
        Source enabled = createAndSaveSource("Enabled RSS", SourceType.RSS_FEED);
        enabled.setEnabled(true);
        repository.save(enabled);

        Source disabled = createAndSaveSource("Disabled RSS", SourceType.RSS_FEED);
        disabled.setEnabled(false);
        repository.save(disabled);

        List<Source> sources = repository.findBySourceTypeAndEnabled(SourceType.RSS_FEED);

        assertThat(sources).hasSize(1);
        assertThat(sources.get(0).getSourceName()).isEqualTo("Enabled RSS");
    }

    @Test
    void shouldNotFindDeletedInBySourceType() {
        Source active = createAndSaveSource("Active", SourceType.VCRU_NEWS);

        Source deleted = createAndSaveSource("Deleted", SourceType.VCRU_NEWS);
        deleted.markDeleted();
        repository.save(deleted);

        List<Source> sources = repository.findBySourceType(SourceType.VCRU_NEWS);

        assertThat(sources).hasSize(1);
        assertThat(sources.get(0).getSourceName()).isEqualTo("Active");
    }

    @Test
    void shouldSaveAndRetrieveWithJsonbConfig() {
        Source source = createTestSource("Test", SourceType.TELEGRAM_CHANNEL);
        Map<String, Object> config = new HashMap<>();
        config.put("channelUsername", "@test");
        config.put("fetchHistory", true);
        config.put("maxMessages", 100);
        source.setConfig(config);

        Source saved = repository.save(source);
        Source retrieved = repository.findById(saved.getId()).orElseThrow();

        assertThat(retrieved.getConfig()).containsEntry("channelUsername", "@test");
        assertThat(retrieved.getConfig()).containsEntry("fetchHistory", true);
        assertThat(retrieved.getConfig()).containsEntry("maxMessages", 100);
    }

    @Test
    void shouldSetTimestampsAutomatically() {
        Source source = createTestSource("Test", SourceType.HABR_HUB);

        Source saved = repository.save(source);

        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
        assertThat(saved.getCreatedAt()).isBeforeOrEqualTo(Instant.now());
        assertThat(saved.getUpdatedAt()).isBeforeOrEqualTo(Instant.now());
    }

    @Test
    void shouldUpdateTimestampOnUpdate() throws InterruptedException {
        Source source = createAndSaveSource("Test", SourceType.TELEGRAM_CHANNEL);
        repository.flush();
        Instant originalUpdatedAt = source.getUpdatedAt();

        Thread.sleep(1000);

        source.setSourceName("Updated Name");
        Source updated = repository.save(source);
        repository.flush();

        assertThat(updated.getUpdatedAt()).isAfter(originalUpdatedAt);
        assertThat(updated.getCreatedAt()).isEqualTo(source.getCreatedAt());
    }

    private Source createAndSaveSource(String name, SourceType type) {
        Source source = createTestSource(name, type);
        return repository.save(source);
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
