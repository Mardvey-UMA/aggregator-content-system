package com.contentagg.parser.dto.config;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Objects;

public class HabrConfigDto {

    @JsonProperty("base_url")
    private String baseUrl;

    @JsonProperty("api_endpoint")
    private String apiEndpoint;

    @JsonProperty("categories")
    private List<String> categories;

    @JsonProperty("min_rating")
    private Integer minRating;

    @JsonProperty("max_items_per_batch")
    private Integer maxItemsPerBatch;

    @JsonProperty("request_timeout_ms")
    private Integer requestTimeoutMs;

    @JsonProperty("retry_count")
    private Integer retryCount;

    @JsonProperty("rate_limit_per_minute")
    private Integer rateLimitPerMinute;

    public HabrConfigDto() {
    }

    public HabrConfigDto(String baseUrl, String apiEndpoint, List<String> categories,
                         Integer minRating, Integer maxItemsPerBatch, Integer requestTimeoutMs,
                         Integer retryCount, Integer rateLimitPerMinute) {
        this.baseUrl = baseUrl;
        this.apiEndpoint = apiEndpoint;
        this.categories = categories;
        this.minRating = minRating;
        this.maxItemsPerBatch = maxItemsPerBatch;
        this.requestTimeoutMs = requestTimeoutMs;
        this.retryCount = retryCount;
        this.rateLimitPerMinute = rateLimitPerMinute;
    }

    public static HabrConfigDtoBuilder builder() {
        return new HabrConfigDtoBuilder();
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getApiEndpoint() {
        return apiEndpoint;
    }

    public void setApiEndpoint(String apiEndpoint) {
        this.apiEndpoint = apiEndpoint;
    }

    public List<String> getCategories() {
        return categories;
    }

    public void setCategories(List<String> categories) {
        this.categories = categories;
    }

    public Integer getMinRating() {
        return minRating;
    }

    public void setMinRating(Integer minRating) {
        this.minRating = minRating;
    }

    public Integer getMaxItemsPerBatch() {
        return maxItemsPerBatch;
    }

    public void setMaxItemsPerBatch(Integer maxItemsPerBatch) {
        this.maxItemsPerBatch = maxItemsPerBatch;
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

    public Integer getRateLimitPerMinute() {
        return rateLimitPerMinute;
    }

    public void setRateLimitPerMinute(Integer rateLimitPerMinute) {
        this.rateLimitPerMinute = rateLimitPerMinute;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        HabrConfigDto that = (HabrConfigDto) o;
        return Objects.equals(baseUrl, that.baseUrl) &&
               Objects.equals(apiEndpoint, that.apiEndpoint) &&
               Objects.equals(categories, that.categories) &&
               Objects.equals(minRating, that.minRating) &&
               Objects.equals(maxItemsPerBatch, that.maxItemsPerBatch) &&
               Objects.equals(requestTimeoutMs, that.requestTimeoutMs) &&
               Objects.equals(retryCount, that.retryCount) &&
               Objects.equals(rateLimitPerMinute, that.rateLimitPerMinute);
    }

    @Override
    public int hashCode() {
        return Objects.hash(baseUrl, apiEndpoint, categories, minRating, maxItemsPerBatch, requestTimeoutMs, retryCount, rateLimitPerMinute);
    }

    @Override
    public String toString() {
        return "HabrConfigDto{" +
               "baseUrl='" + baseUrl + '\'' +
               ", apiEndpoint='" + apiEndpoint + '\'' +
               ", categories=" + categories +
               ", minRating=" + minRating +
               ", maxItemsPerBatch=" + maxItemsPerBatch +
               ", requestTimeoutMs=" + requestTimeoutMs +
               ", retryCount=" + retryCount +
               ", rateLimitPerMinute=" + rateLimitPerMinute +
               '}';
    }

    public static class HabrConfigDtoBuilder {
        private String baseUrl;
        private String apiEndpoint;
        private List<String> categories;
        private Integer minRating;
        private Integer maxItemsPerBatch;
        private Integer requestTimeoutMs;
        private Integer retryCount;
        private Integer rateLimitPerMinute;

        public HabrConfigDtoBuilder baseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
            return this;
        }

        public HabrConfigDtoBuilder apiEndpoint(String apiEndpoint) {
            this.apiEndpoint = apiEndpoint;
            return this;
        }

        public HabrConfigDtoBuilder categories(List<String> categories) {
            this.categories = categories;
            return this;
        }

        public HabrConfigDtoBuilder minRating(Integer minRating) {
            this.minRating = minRating;
            return this;
        }

        public HabrConfigDtoBuilder maxItemsPerBatch(Integer maxItemsPerBatch) {
            this.maxItemsPerBatch = maxItemsPerBatch;
            return this;
        }

        public HabrConfigDtoBuilder requestTimeoutMs(Integer requestTimeoutMs) {
            this.requestTimeoutMs = requestTimeoutMs;
            return this;
        }

        public HabrConfigDtoBuilder retryCount(Integer retryCount) {
            this.retryCount = retryCount;
            return this;
        }

        public HabrConfigDtoBuilder rateLimitPerMinute(Integer rateLimitPerMinute) {
            this.rateLimitPerMinute = rateLimitPerMinute;
            return this;
        }

        public HabrConfigDto build() {
            return new HabrConfigDto(baseUrl, apiEndpoint, categories, minRating, maxItemsPerBatch, requestTimeoutMs, retryCount, rateLimitPerMinute);
        }
    }
}
