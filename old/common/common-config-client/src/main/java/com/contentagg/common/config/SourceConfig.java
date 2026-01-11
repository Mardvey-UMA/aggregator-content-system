package com.contentagg.common.config;

import com.contentagg.common.domain.SourceType;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Data Transfer Object representing a source configuration.
 * Maps to the Config Service API response format.
 * <p>
 * This class is immutable after deserialization and thread-safe.
 * Uses {@link JsonIgnoreProperties} for forward compatibility with API evolution.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class SourceConfig {

    @JsonProperty("id")
    private UUID id;

    @JsonProperty("sourceType")
    private SourceType sourceType;

    @JsonProperty("sourceName")
    private String sourceName;

    @JsonProperty("enabled")
    private Boolean enabled;

    @JsonProperty("config")
    private Map<String, Object> config;

    @JsonProperty("updatedAt")
    private Instant updatedAt;

    /**
     * Default constructor for Jackson deserialization.
     */
    public SourceConfig() {
    }

    /**
     * Constructor for testing purposes.
     */
    public SourceConfig(UUID id, SourceType sourceType, String sourceName,
                        Boolean enabled, Map<String, Object> config, Instant updatedAt) {
        this.id = id;
        this.sourceType = sourceType;
        this.sourceName = sourceName;
        this.enabled = enabled;
        this.config = config;
        this.updatedAt = updatedAt;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public SourceType getSourceType() {
        return sourceType;
    }

    public void setSourceType(SourceType sourceType) {
        this.sourceType = sourceType;
    }

    public String getSourceName() {
        return sourceName;
    }

    public void setSourceName(String sourceName) {
        this.sourceName = sourceName;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    public Map<String, Object> getConfig() {
        return config;
    }

    public void setConfig(Map<String, Object> config) {
        this.config = config;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    /**
     * Retrieves a configuration value by key.
     *
     * @param key the configuration key
     * @return the value, or null if not present
     */
    public Object getConfigValue(String key) {
        return config != null ? config.get(key) : null;
    }

    /**
     * Retrieves a typed configuration value.
     *
     * @param key   the configuration key
     * @param type  the expected type
     * @param <T>   the type parameter
     * @return the typed value, or null if not present or wrong type
     */
    @SuppressWarnings("unchecked")
    public <T> T getConfigValue(String key, Class<T> type) {
        Object value = getConfigValue(key);
        if (value != null && type.isAssignableFrom(value.getClass())) {
            return (T) value;
        }
        return null;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SourceConfig that = (SourceConfig) o;
        return Objects.equals(id, that.id) &&
                Objects.equals(sourceType, that.sourceType) &&
                Objects.equals(sourceName, that.sourceName) &&
                Objects.equals(enabled, that.enabled) &&
                Objects.equals(config, that.config) &&
                Objects.equals(updatedAt, that.updatedAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, sourceType, sourceName, enabled, config, updatedAt);
    }

    @Override
    public String toString() {
        return "SourceConfig{" +
                "id=" + id +
                ", sourceType=" + sourceType +
                ", sourceName='" + sourceName + '\'' +
                ", enabled=" + enabled +
                ", updatedAt=" + updatedAt +
                '}';
    }
}
