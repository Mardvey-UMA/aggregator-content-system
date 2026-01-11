package com.contentagg.common.config;

import com.contentagg.common.domain.SourceType;

import java.time.Duration;
import java.util.Objects;

/**
 * Configuration properties for the Config Client.
 * <p>
 * This class holds all configurable parameters for the client's behavior,
 * including polling intervals, retry policies, and circuit breaker settings.
 * <p>
 * Use the builder pattern for convenient configuration:
 * <pre>
 * ConfigClientProperties props = ConfigClientProperties.builder()
 *     .configServiceUrl("http://config-service:8081")
 *     .sourceType(SourceType.TELEGRAM_CHANNEL)
 *     .pollInterval(Duration.ofSeconds(30))
 *     .build();
 * </pre>
 */
public class ConfigClientProperties {

    private String configServiceUrl;
    private SourceType sourceType;
    private Duration pollInterval;
    private Duration cacheTtl;
    private int maxRetryAttempts;
    private Duration retryBackoff;
    private int circuitBreakerFailureThreshold;
    private Duration circuitBreakerWaitDuration;
    private Duration httpConnectTimeout;
    private Duration httpReadTimeout;

    /**
     * Default constructor with sensible defaults.
     */
    public ConfigClientProperties() {
        this.configServiceUrl = "http://localhost:8081";
        this.pollInterval = Duration.ofSeconds(30);
        this.cacheTtl = Duration.ofMinutes(1);
        this.maxRetryAttempts = 3;
        this.retryBackoff = Duration.ofSeconds(2);
        this.circuitBreakerFailureThreshold = 50;
        this.circuitBreakerWaitDuration = Duration.ofSeconds(30);
        this.httpConnectTimeout = Duration.ofSeconds(5);
        this.httpReadTimeout = Duration.ofSeconds(10);
    }

    /**
     * Creates a new builder instance.
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Validates the properties.
     *
     * @throws IllegalArgumentException if any property is invalid
     */
    public void validate() {
        if (configServiceUrl == null || configServiceUrl.trim().isEmpty()) {
            throw new IllegalArgumentException("configServiceUrl cannot be null or empty");
        }
        if (sourceType == null) {
            throw new IllegalArgumentException("sourceType cannot be null");
        }
        if (pollInterval == null || pollInterval.isNegative() || pollInterval.isZero()) {
            throw new IllegalArgumentException("pollInterval must be positive");
        }
        if (cacheTtl == null || cacheTtl.isNegative()) {
            throw new IllegalArgumentException("cacheTtl must be non-negative");
        }
        if (maxRetryAttempts < 0) {
            throw new IllegalArgumentException("maxRetryAttempts must be non-negative");
        }
        if (retryBackoff == null || retryBackoff.isNegative()) {
            throw new IllegalArgumentException("retryBackoff must be non-negative");
        }
        if (circuitBreakerFailureThreshold < 1 || circuitBreakerFailureThreshold > 100) {
            throw new IllegalArgumentException("circuitBreakerFailureThreshold must be between 1 and 100");
        }
    }

    // Getters and Setters

    public String getConfigServiceUrl() {
        return configServiceUrl;
    }

    public void setConfigServiceUrl(String configServiceUrl) {
        this.configServiceUrl = configServiceUrl;
    }

    public SourceType getSourceType() {
        return sourceType;
    }

    public void setSourceType(SourceType sourceType) {
        this.sourceType = sourceType;
    }

    public Duration getPollInterval() {
        return pollInterval;
    }

    public void setPollInterval(Duration pollInterval) {
        this.pollInterval = pollInterval;
    }

    public Duration getCacheTtl() {
        return cacheTtl;
    }

    public void setCacheTtl(Duration cacheTtl) {
        this.cacheTtl = cacheTtl;
    }

    public int getMaxRetryAttempts() {
        return maxRetryAttempts;
    }

    public void setMaxRetryAttempts(int maxRetryAttempts) {
        this.maxRetryAttempts = maxRetryAttempts;
    }

    public Duration getRetryBackoff() {
        return retryBackoff;
    }

    public void setRetryBackoff(Duration retryBackoff) {
        this.retryBackoff = retryBackoff;
    }

    public int getCircuitBreakerFailureThreshold() {
        return circuitBreakerFailureThreshold;
    }

    public void setCircuitBreakerFailureThreshold(int circuitBreakerFailureThreshold) {
        this.circuitBreakerFailureThreshold = circuitBreakerFailureThreshold;
    }

    public Duration getCircuitBreakerWaitDuration() {
        return circuitBreakerWaitDuration;
    }

    public void setCircuitBreakerWaitDuration(Duration circuitBreakerWaitDuration) {
        this.circuitBreakerWaitDuration = circuitBreakerWaitDuration;
    }

    public Duration getHttpConnectTimeout() {
        return httpConnectTimeout;
    }

    public void setHttpConnectTimeout(Duration httpConnectTimeout) {
        this.httpConnectTimeout = httpConnectTimeout;
    }

    public Duration getHttpReadTimeout() {
        return httpReadTimeout;
    }

    public void setHttpReadTimeout(Duration httpReadTimeout) {
        this.httpReadTimeout = httpReadTimeout;
    }

    @Override
    public String toString() {
        return "ConfigClientProperties{" +
                "configServiceUrl='" + configServiceUrl + '\'' +
                ", sourceType=" + sourceType +
                ", pollInterval=" + pollInterval +
                ", cacheTtl=" + cacheTtl +
                ", maxRetryAttempts=" + maxRetryAttempts +
                ", retryBackoff=" + retryBackoff +
                ", circuitBreakerFailureThreshold=" + circuitBreakerFailureThreshold +
                ", circuitBreakerWaitDuration=" + circuitBreakerWaitDuration +
                '}';
    }

    /**
     * Builder for ConfigClientProperties.
     */
    public static class Builder {
        private final ConfigClientProperties properties;

        private Builder() {
            this.properties = new ConfigClientProperties();
        }

        public Builder configServiceUrl(String configServiceUrl) {
            properties.setConfigServiceUrl(configServiceUrl);
            return this;
        }

        public Builder sourceType(SourceType sourceType) {
            properties.setSourceType(sourceType);
            return this;
        }

        public Builder pollInterval(Duration pollInterval) {
            properties.setPollInterval(pollInterval);
            return this;
        }

        public Builder cacheTtl(Duration cacheTtl) {
            properties.setCacheTtl(cacheTtl);
            return this;
        }

        public Builder maxRetryAttempts(int maxRetryAttempts) {
            properties.setMaxRetryAttempts(maxRetryAttempts);
            return this;
        }

        public Builder retryBackoff(Duration retryBackoff) {
            properties.setRetryBackoff(retryBackoff);
            return this;
        }

        public Builder circuitBreakerFailureThreshold(int threshold) {
            properties.setCircuitBreakerFailureThreshold(threshold);
            return this;
        }

        public Builder circuitBreakerWaitDuration(Duration duration) {
            properties.setCircuitBreakerWaitDuration(duration);
            return this;
        }

        public Builder httpConnectTimeout(Duration timeout) {
            properties.setHttpConnectTimeout(timeout);
            return this;
        }

        public Builder httpReadTimeout(Duration timeout) {
            properties.setHttpReadTimeout(timeout);
            return this;
        }

        public ConfigClientProperties build() {
            properties.validate();
            return properties;
        }
    }
}
