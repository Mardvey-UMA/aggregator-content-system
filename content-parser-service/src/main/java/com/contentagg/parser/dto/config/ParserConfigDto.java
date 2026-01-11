package com.contentagg.parser.dto.config;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;
import java.util.Objects;

public class ParserConfigDto {

    @JsonProperty("config_id")
    private String configId;

    @JsonProperty("source_type")
    private String sourceType;

    @JsonProperty("enabled")
    private Boolean enabled;

    @JsonProperty("habr_config")
    private HabrConfigDto habrConfig;

    @JsonProperty("vcru_config")
    private VcruConfigDto vcruConfig;

    @JsonProperty("rss_config")
    private RssConfigDto rssConfig;

    @JsonProperty("created_at")
    private LocalDateTime createdAt;

    @JsonProperty("updated_at")
    private LocalDateTime updatedAt;

    public ParserConfigDto() {
    }

    public ParserConfigDto(String configId, String sourceType, Boolean enabled,
                          HabrConfigDto habrConfig, VcruConfigDto vcruConfig,
                          RssConfigDto rssConfig, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.configId = configId;
        this.sourceType = sourceType;
        this.enabled = enabled;
        this.habrConfig = habrConfig;
        this.vcruConfig = vcruConfig;
        this.rssConfig = rssConfig;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static ParserConfigDtoBuilder builder() {
        return new ParserConfigDtoBuilder();
    }

    public String getConfigId() {
        return configId;
    }

    public void setConfigId(String configId) {
        this.configId = configId;
    }

    public String getSourceType() {
        return sourceType;
    }

    public void setSourceType(String sourceType) {
        this.sourceType = sourceType;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    public HabrConfigDto getHabrConfig() {
        return habrConfig;
    }

    public void setHabrConfig(HabrConfigDto habrConfig) {
        this.habrConfig = habrConfig;
    }

    public VcruConfigDto getVcruConfig() {
        return vcruConfig;
    }

    public void setVcruConfig(VcruConfigDto vcruConfig) {
        this.vcruConfig = vcruConfig;
    }

    public RssConfigDto getRssConfig() {
        return rssConfig;
    }

    public void setRssConfig(RssConfigDto rssConfig) {
        this.rssConfig = rssConfig;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ParserConfigDto that = (ParserConfigDto) o;
        return Objects.equals(configId, that.configId) &&
               Objects.equals(sourceType, that.sourceType) &&
               Objects.equals(enabled, that.enabled) &&
               Objects.equals(habrConfig, that.habrConfig) &&
               Objects.equals(vcruConfig, that.vcruConfig) &&
               Objects.equals(rssConfig, that.rssConfig) &&
               Objects.equals(createdAt, that.createdAt) &&
               Objects.equals(updatedAt, that.updatedAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(configId, sourceType, enabled, habrConfig, vcruConfig, rssConfig, createdAt, updatedAt);
    }

    @Override
    public String toString() {
        return "ParserConfigDto{" +
               "configId='" + configId + '\'' +
               ", sourceType='" + sourceType + '\'' +
               ", enabled=" + enabled +
               ", habrConfig=" + habrConfig +
               ", vcruConfig=" + vcruConfig +
               ", rssConfig=" + rssConfig +
               ", createdAt=" + createdAt +
               ", updatedAt=" + updatedAt +
               '}';
    }

    public static class ParserConfigDtoBuilder {
        private String configId;
        private String sourceType;
        private Boolean enabled;
        private HabrConfigDto habrConfig;
        private VcruConfigDto vcruConfig;
        private RssConfigDto rssConfig;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public ParserConfigDtoBuilder configId(String configId) {
            this.configId = configId;
            return this;
        }

        public ParserConfigDtoBuilder sourceType(String sourceType) {
            this.sourceType = sourceType;
            return this;
        }

        public ParserConfigDtoBuilder enabled(Boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        public ParserConfigDtoBuilder habrConfig(HabrConfigDto habrConfig) {
            this.habrConfig = habrConfig;
            return this;
        }

        public ParserConfigDtoBuilder vcruConfig(VcruConfigDto vcruConfig) {
            this.vcruConfig = vcruConfig;
            return this;
        }

        public ParserConfigDtoBuilder rssConfig(RssConfigDto rssConfig) {
            this.rssConfig = rssConfig;
            return this;
        }

        public ParserConfigDtoBuilder createdAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public ParserConfigDtoBuilder updatedAt(LocalDateTime updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }

        public ParserConfigDto build() {
            return new ParserConfigDto(configId, sourceType, enabled, habrConfig, vcruConfig, rssConfig, createdAt, updatedAt);
        }
    }
}
