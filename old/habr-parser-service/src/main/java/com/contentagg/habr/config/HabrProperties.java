package com.contentagg.habr.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Configuration properties for Habr API and HTML parsing.
 * 
 * Maps to application.yml:
 * habr:
 *   api:
 *     base-url: https://habr.com/kek/v2
 *     timeout: 10s
 *     rate-limit: 30
 *     params:
 *       fl: ru
 *       hl: ru
 *   html:
 *     user-agent: ContentAggregator/1.0
 *     timeout: 10s
 */
@Component
@ConfigurationProperties(prefix = "habr")
public class HabrProperties {

    private Api api = new Api();
    private Html html = new Html();

    public Api getApi() {
        return api;
    }

    public void setApi(Api api) {
        this.api = api;
    }

    public Html getHtml() {
        return html;
    }

    public void setHtml(Html html) {
        this.html = html;
    }

    public static class Api {
        private String baseUrl = "https://habr.com/kek/v2";
        private Duration timeout = Duration.ofSeconds(10);
        private int rateLimit = 30;
        private Params params = new Params();

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public Duration getTimeout() {
            return timeout;
        }

        public void setTimeout(Duration timeout) {
            this.timeout = timeout;
        }

        public int getRateLimit() {
            return rateLimit;
        }

        public void setRateLimit(int rateLimit) {
            this.rateLimit = rateLimit;
        }

        public Params getParams() {
            return params;
        }

        public void setParams(Params params) {
            this.params = params;
        }
    }

    public static class Params {
        private String fl = "ru";
        private String hl = "ru";

        public String getFl() {
            return fl;
        }

        public void setFl(String fl) {
            this.fl = fl;
        }

        public String getHl() {
            return hl;
        }

        public void setHl(String hl) {
            this.hl = hl;
        }
    }

    public static class Html {
        private String userAgent = "ContentAggregator/1.0";
        private Duration timeout = Duration.ofSeconds(10);

        public String getUserAgent() {
            return userAgent;
        }

        public void setUserAgent(String userAgent) {
            this.userAgent = userAgent;
        }

        public Duration getTimeout() {
            return timeout;
        }

        public void setTimeout(Duration timeout) {
            this.timeout = timeout;
        }
    }
}
