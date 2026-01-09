package com.contentagg.configservice.api;

import com.contentagg.configservice.domain.Source;
import com.contentagg.common.domain.SourceType;
import com.contentagg.configservice.repository.SourceRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.HashMap;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@org.springframework.transaction.annotation.Transactional
class SourceControllerTest {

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
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private SourceRepository repository;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
    }

    @Test
    void shouldGetAllSources() throws Exception {
        createAndSaveSource("Source 1", SourceType.TELEGRAM_CHANNEL);
        createAndSaveSource("Source 2", SourceType.HABR_COMPANY);

        mockMvc.perform(get("/api/v1/sources"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)))
            .andExpect(jsonPath("$[*].sourceName", hasItems("Source 1", "Source 2")));
    }

    @Test
    void shouldGetEnabledSourcesOnly() throws Exception {
        Source enabled = createAndSaveSource("Enabled", SourceType.TELEGRAM_CHANNEL);
        enabled.setEnabled(true);
        repository.save(enabled);

        Source disabled = createAndSaveSource("Disabled", SourceType.HABR_COMPANY);
        disabled.setEnabled(false);
        repository.save(disabled);

        mockMvc.perform(get("/api/v1/sources")
                .param("enabledOnly", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].sourceName", is("Enabled")));
    }

    @Test
    void shouldGetSourceById() throws Exception {
        Source source = createAndSaveSource("Test Source", SourceType.RSS_FEED);

        mockMvc.perform(get("/api/v1/sources/{id}", source.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id", is(source.getId().toString())))
            .andExpect(jsonPath("$.sourceName", is("Test Source")))
            .andExpect(jsonPath("$.sourceType", is("RSS_FEED")));
    }

    @Test
    void shouldReturn404ForNonExistentSource() throws Exception {
        mockMvc.perform(get("/api/v1/sources/{id}", "00000000-0000-0000-0000-000000000000"))
            .andExpect(status().isNotFound());
    }

    @Test
    void shouldGetSourcesByType() throws Exception {
        createAndSaveSource("Telegram 1", SourceType.TELEGRAM_CHANNEL);
        createAndSaveSource("Telegram 2", SourceType.TELEGRAM_CHANNEL);
        createAndSaveSource("Habr", SourceType.HABR_COMPANY);

        mockMvc.perform(get("/api/v1/sources/by-type/{type}", "TELEGRAM_CHANNEL"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)))
            .andExpect(jsonPath("$[*].sourceType", everyItem(is("TELEGRAM_CHANNEL"))));
    }

    @Test
    void shouldCreateSource() throws Exception {
        Map<String, Object> config = new HashMap<>();
        config.put("channelUsername", "@test");
        config.put("fetchHistory", false);

        Source source = new Source();
        source.setSourceType(SourceType.TELEGRAM_CHANNEL);
        source.setSourceName("New Source");
        source.setEnabled(true);
        source.setConfig(config);

        mockMvc.perform(post("/api/v1/sources")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(source)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id", notNullValue()))
            .andExpect(jsonPath("$.sourceName", is("New Source")))
            .andExpect(jsonPath("$.sourceType", is("TELEGRAM_CHANNEL")))
            .andExpect(jsonPath("$.config.channelUsername", is("@test")));
    }

    @Test
    void shouldReturn400ForInvalidConfig() throws Exception {
        Source source = new Source();
        source.setSourceType(SourceType.TELEGRAM_CHANNEL);
        source.setSourceName("Invalid Source");
        source.setEnabled(true);
        source.setConfig(new HashMap<>());

        mockMvc.perform(post("/api/v1/sources")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(source)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status", is(400)))
            .andExpect(jsonPath("$.message", containsString("Source config cannot be empty")));
    }

    @Test
    void shouldUpdateSource() throws Exception {
        Source existing = createAndSaveSource("Original", SourceType.HABR_HUB);

        Map<String, Object> newConfig = new HashMap<>();
        newConfig.put("url", "https://new-url.com");

        Source update = new Source();
        update.setSourceType(SourceType.HABR_HUB);
        update.setSourceName("Updated Name");
        update.setEnabled(false);
        update.setConfig(newConfig);

        mockMvc.perform(put("/api/v1/sources/{id}", existing.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.sourceName", is("Updated Name")))
            .andExpect(jsonPath("$.enabled", is(false)))
            .andExpect(jsonPath("$.config.url", is("https://new-url.com")));
    }

    @Test
    void shouldReturn404WhenUpdatingNonExistentSource() throws Exception {
        Map<String, Object> config = new HashMap<>();
        config.put("key", "value");

        Source update = new Source();
        update.setSourceType(SourceType.TELEGRAM_CHANNEL);
        update.setSourceName("Update");
        update.setEnabled(true);
        update.setConfig(config);

        mockMvc.perform(put("/api/v1/sources/{id}", "00000000-0000-0000-0000-000000000000")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update)))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status", is(404)));
    }

    @Test
    void shouldDeleteSource() throws Exception {
        Source source = createAndSaveSource("To Delete", SourceType.VCRU_ARTICLE);

        mockMvc.perform(delete("/api/v1/sources/{id}", source.getId()))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/sources/{id}", source.getId()))
            .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturn404WhenDeletingNonExistentSource() throws Exception {
        mockMvc.perform(delete("/api/v1/sources/{id}", "00000000-0000-0000-0000-000000000000"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status", is(404)));
    }

    @Test
    void shouldFilterEnabledSourcesByType() throws Exception {
        Source enabled = createAndSaveSource("Enabled", SourceType.RSS_FEED);
        enabled.setEnabled(true);
        repository.save(enabled);

        Source disabled = createAndSaveSource("Disabled", SourceType.RSS_FEED);
        disabled.setEnabled(false);
        repository.save(disabled);

        mockMvc.perform(get("/api/v1/sources/by-type/{type}", "RSS_FEED")
                .param("enabledOnly", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].sourceName", is("Enabled")));
    }

    private Source createAndSaveSource(String name, SourceType type) {
        Source source = new Source();
        source.setSourceName(name);
        source.setSourceType(type);
        source.setEnabled(true);

        Map<String, Object> config = new HashMap<>();
        config.put("url", "https://example.com");
        source.setConfig(config);

        return repository.save(source);
    }
}
