package com.contentagg.parser.dto.config;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;
import java.util.Objects;

public class ConfigUpdateEventDto {

    @JsonProperty("event_id")
    private String eventId;

    @JsonProperty("config_id")
    private String configId;

    @JsonProperty("source_type")
    private String sourceType;

    @JsonProperty("event_type")
    private String eventType; // CREATED, UPDATED, DELETED

    @JsonProperty("changed_fields")
    private String changedFields; // JSON строка с измененными полями

    @JsonProperty("timestamp")
    private LocalDateTime timestamp;

    public ConfigUpdateEventDto() {
    }

    public ConfigUpdateEventDto(String eventId, String configId, String sourceType,
                                String eventType, String changedFields, LocalDateTime timestamp) {
        this.eventId = eventId;
        this.configId = configId;
        this.sourceType = sourceType;
        this.eventType = eventType;
        this.changedFields = changedFields;
        this.timestamp = timestamp;
    }

    public static ConfigUpdateEventDtoBuilder builder() {
        return new ConfigUpdateEventDtoBuilder();
    }

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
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

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public String getChangedFields() {
        return changedFields;
    }

    public void setChangedFields(String changedFields) {
        this.changedFields = changedFields;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ConfigUpdateEventDto that = (ConfigUpdateEventDto) o;
        return Objects.equals(eventId, that.eventId) &&
               Objects.equals(configId, that.configId) &&
               Objects.equals(sourceType, that.sourceType) &&
               Objects.equals(eventType, that.eventType) &&
               Objects.equals(changedFields, that.changedFields) &&
               Objects.equals(timestamp, that.timestamp);
    }

    @Override
    public int hashCode() {
        return Objects.hash(eventId, configId, sourceType, eventType, changedFields, timestamp);
    }

    @Override
    public String toString() {
        return "ConfigUpdateEventDto{" +
               "eventId='" + eventId + '\'' +
               ", configId='" + configId + '\'' +
               ", sourceType='" + sourceType + '\'' +
               ", eventType='" + eventType + '\'' +
               ", changedFields='" + changedFields + '\'' +
               ", timestamp=" + timestamp +
               '}';
    }

    public static class ConfigUpdateEventDtoBuilder {
        private String eventId;
        private String configId;
        private String sourceType;
        private String eventType;
        private String changedFields;
        private LocalDateTime timestamp;

        public ConfigUpdateEventDtoBuilder eventId(String eventId) {
            this.eventId = eventId;
            return this;
        }

        public ConfigUpdateEventDtoBuilder configId(String configId) {
            this.configId = configId;
            return this;
        }

        public ConfigUpdateEventDtoBuilder sourceType(String sourceType) {
            this.sourceType = sourceType;
            return this;
        }

        public ConfigUpdateEventDtoBuilder eventType(String eventType) {
            this.eventType = eventType;
            return this;
        }

        public ConfigUpdateEventDtoBuilder changedFields(String changedFields) {
            this.changedFields = changedFields;
            return this;
        }

        public ConfigUpdateEventDtoBuilder timestamp(LocalDateTime timestamp) {
            this.timestamp = timestamp;
            return this;
        }

        public ConfigUpdateEventDto build() {
            return new ConfigUpdateEventDto(eventId, configId, sourceType, eventType, changedFields, timestamp);
        }
    }
}
