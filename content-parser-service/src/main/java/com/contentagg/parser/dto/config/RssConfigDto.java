package com.contentagg.parser.dto.config;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Objects;

public class RssConfigDto {

    @JsonProperty("feeds")
    private List<String> feeds;

    @JsonProperty("request_timeout_ms")
    private Integer requestTimeoutMs;

    @JsonProperty("retry_count")
    private Integer retryCount;

    @JsonProperty("items_per_feed")
    private Integer itemsPerFeed;

    @JsonProperty("deduplication_enabled")
    private Boolean deduplicationEnabled;

    @JsonProperty("cache_ttl_hours")
    private Integer cacheTtlHours;

    public RssConfigDto() {
    }

    public RssConfigDto(List<String> feeds, Integer requestTimeoutMs, Integer retryCount,
                        Integer itemsPerFeed, Boolean deduplicationEnabled, Integer cacheTtlHours) {
        this.feeds = feeds;
        this.requestTimeoutMs = requestTimeoutMs;
        this.retryCount = retryCount;
        this.itemsPerFeed = itemsPerFeed;
        this.deduplicationEnabled = deduplicationEnabled;
        this.cacheTtlHours = cacheTtlHours;
    }

    public static RssConfigDtoBuilder builder() {
        return new RssConfigDtoBuilder();
    }

    public List<String> getFeeds() {
        return feeds;
    }

    public void setFeeds(List<String> feeds) {
        this.feeds = feeds;
    }

    public Integer getRequestTimeoutMs() {
        return requestTimeoutMs;
    }

    public void setRequestTimeoutMs(Integer requestTimeoutMs) {
        this.requestTimeoutMs = requestTimeoutMs;
    }

    public Integer getRetryCount() {
        return retryCount;
    }

    public void setRetryCount(Integer retryCount) {
        this.retryCount = retryCount;
    }

    public Integer getItemsPerFeed() {
        return itemsPerFeed;
    }

    public void setItemsPerFeed(Integer itemsPerFeed) {
        this.itemsPerFeed = itemsPerFeed;
    }

    public Boolean getDeduplicationEnabled() {
        return deduplicationEnabled;
    }

    public void setDeduplicationEnabled(Boolean deduplicationEnabled) {
        this.deduplicationEnabled = deduplicationEnabled;
    }

    public Integer getCacheTtlHours() {
        return cacheTtlHours;
    }

    public void setCacheTtlHours(Integer cacheTtlHours) {
        this.cacheTtlHours = cacheTtlHours;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        RssConfigDto that = (RssConfigDto) o;
        return Objects.equals(feeds, that.feeds) &&
               Objects.equals(requestTimeoutMs, that.requestTimeoutMs) &&
               Objects.equals(retryCount, that.retryCount) &&
               Objects.equals(itemsPerFeed, that.itemsPerFeed) &&
               Objects.equals(deduplicationEnabled, that.deduplicationEnabled) &&
               Objects.equals(cacheTtlHours, that.cacheTtlHours);
    }

    @Override
    public int hashCode() {
        return Objects.hash(feeds, requestTimeoutMs, retryCount, itemsPerFeed, deduplicationEnabled, cacheTtlHours);
    }

    @Override
    public String toString() {
        return "RssConfigDto{" +
               "feeds=" + feeds +
               ", requestTimeoutMs=" + requestTimeoutMs +
               ", retryCount=" + retryCount +
               ", itemsPerFeed=" + itemsPerFeed +
               ", deduplicationEnabled=" + deduplicationEnabled +
               ", cacheTtlHours=" + cacheTtlHours +
               '}';
    }

    public static class RssConfigDtoBuilder {
        private List<String> feeds;
        private Integer requestTimeoutMs;
        private Integer retryCount;
        private Integer itemsPerFeed;
        private Boolean deduplicationEnabled;
        private Integer cacheTtlHours;

        public RssConfigDtoBuilder feeds(List<String> feeds) {
            this.feeds = feeds;
            return this;
        }

        public RssConfigDtoBuilder requestTimeoutMs(Integer requestTimeoutMs) {
            this.requestTimeoutMs = requestTimeoutMs;
            return this;
        }

        public RssConfigDtoBuilder retryCount(Integer retryCount) {
            this.retryCount = retryCount;
            return this;
        }

        public RssConfigDtoBuilder itemsPerFeed(Integer itemsPerFeed) {
            this.itemsPerFeed = itemsPerFeed;
            return this;
        }

        public RssConfigDtoBuilder deduplicationEnabled(Boolean deduplicationEnabled) {
            this.deduplicationEnabled = deduplicationEnabled;
            return this;
        }

        public RssConfigDtoBuilder cacheTtlHours(Integer cacheTtlHours) {
            this.cacheTtlHours = cacheTtlHours;
            return this;
        }

        public RssConfigDto build() {
            return new RssConfigDto(feeds, requestTimeoutMs, retryCount, itemsPerFeed, deduplicationEnabled, cacheTtlHours);
        }
    }
}
