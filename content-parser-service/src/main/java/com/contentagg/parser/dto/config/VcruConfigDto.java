package com.contentagg.parser.dto.config;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Objects;

public class VcruConfigDto {

    @JsonProperty("base_url")
    private String baseUrl;

    @JsonProperty("api_endpoint")
    private String apiEndpoint;

    @JsonProperty("company_profile_name")
    private String companyProfileName;

    @JsonProperty("company_source_id")
    private String companySourceId;

    @JsonProperty("topics")
    private String topics;

    @JsonProperty("request_timeout_ms")
    private Integer requestTimeoutMs;

    @JsonProperty("retry_count")
    private Integer retryCount;

    @JsonProperty("rate_limit_per_minute")
    private Integer rateLimitPerMinute;

    @JsonProperty("cache_ttl_hours")
    private Integer cacheTtlHours;

    public VcruConfigDto() {
    }

    public VcruConfigDto(String baseUrl, String apiEndpoint, String companyProfileName,
                         String companySourceId, String topics, Integer requestTimeoutMs,
                         Integer retryCount, Integer rateLimitPerMinute, Integer cacheTtlHours) {
        this.baseUrl = baseUrl;
        this.apiEndpoint = apiEndpoint;
        this.companyProfileName = companyProfileName;
        this.companySourceId = companySourceId;
        this.topics = topics;
        this.requestTimeoutMs = requestTimeoutMs;
        this.retryCount = retryCount;
        this.rateLimitPerMinute = rateLimitPerMinute;
        this.cacheTtlHours = cacheTtlHours;
    }

    public static VcruConfigDtoBuilder builder() {
        return new VcruConfigDtoBuilder();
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

    public String getCompanyProfileName() {
        return companyProfileName;
    }

    public void setCompanyProfileName(String companyProfileName) {
        this.companyProfileName = companyProfileName;
    }

    public String getCompanySourceId() {
        return companySourceId;
    }

    public void setCompanySourceId(String companySourceId) {
        this.companySourceId = companySourceId;
    }

    public String getTopics() {
        return topics;
    }

    public void setTopics(String topics) {
        this.topics = topics;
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
        VcruConfigDto that = (VcruConfigDto) o;
        return Objects.equals(baseUrl, that.baseUrl) &&
               Objects.equals(apiEndpoint, that.apiEndpoint) &&
               Objects.equals(companyProfileName, that.companyProfileName) &&
               Objects.equals(companySourceId, that.companySourceId) &&
               Objects.equals(topics, that.topics) &&
               Objects.equals(requestTimeoutMs, that.requestTimeoutMs) &&
               Objects.equals(retryCount, that.retryCount) &&
               Objects.equals(rateLimitPerMinute, that.rateLimitPerMinute) &&
               Objects.equals(cacheTtlHours, that.cacheTtlHours);
    }

    @Override
    public int hashCode() {
        return Objects.hash(baseUrl, apiEndpoint, companyProfileName, companySourceId, topics, requestTimeoutMs, retryCount, rateLimitPerMinute, cacheTtlHours);
    }

    @Override
    public String toString() {
        return "VcruConfigDto{" +
               "baseUrl='" + baseUrl + '\'' +
               ", apiEndpoint='" + apiEndpoint + '\'' +
               ", companyProfileName='" + companyProfileName + '\'' +
               ", companySourceId='" + companySourceId + '\'' +
               ", topics='" + topics + '\'' +
               ", requestTimeoutMs=" + requestTimeoutMs +
               ", retryCount=" + retryCount +
               ", rateLimitPerMinute=" + rateLimitPerMinute +
               ", cacheTtlHours=" + cacheTtlHours +
               '}';
    }

    public static class VcruConfigDtoBuilder {
        private String baseUrl;
        private String apiEndpoint;
        private String companyProfileName;
        private String companySourceId;
        private String topics;
        private Integer requestTimeoutMs;
        private Integer retryCount;
        private Integer rateLimitPerMinute;
        private Integer cacheTtlHours;

        public VcruConfigDtoBuilder baseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
            return this;
        }

        public VcruConfigDtoBuilder apiEndpoint(String apiEndpoint) {
            this.apiEndpoint = apiEndpoint;
            return this;
        }

        public VcruConfigDtoBuilder companyProfileName(String companyProfileName) {
            this.companyProfileName = companyProfileName;
            return this;
        }

        public VcruConfigDtoBuilder companySourceId(String companySourceId) {
            this.companySourceId = companySourceId;
            return this;
        }

        public VcruConfigDtoBuilder topics(String topics) {
            this.topics = topics;
            return this;
        }

        public VcruConfigDtoBuilder requestTimeoutMs(Integer requestTimeoutMs) {
            this.requestTimeoutMs = requestTimeoutMs;
            return this;
        }

        public VcruConfigDtoBuilder retryCount(Integer retryCount) {
            this.retryCount = retryCount;
            return this;
        }

        public VcruConfigDtoBuilder rateLimitPerMinute(Integer rateLimitPerMinute) {
            this.rateLimitPerMinute = rateLimitPerMinute;
            return this;
        }

        public VcruConfigDtoBuilder cacheTtlHours(Integer cacheTtlHours) {
            this.cacheTtlHours = cacheTtlHours;
            return this;
        }

        public VcruConfigDto build() {
            return new VcruConfigDto(baseUrl, apiEndpoint, companyProfileName, companySourceId, topics, requestTimeoutMs, retryCount, rateLimitPerMinute, cacheTtlHours);
        }
    }
}
