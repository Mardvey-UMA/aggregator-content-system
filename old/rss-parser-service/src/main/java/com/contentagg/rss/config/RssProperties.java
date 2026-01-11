package com.contentagg.rss.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * RSS Parser configuration properties.
 *
 * Maps to rss.* properties in application.yml
 */
@Component
@ConfigurationProperties(prefix = "rss")
public class RssProperties {

    private Client client = new Client();

    public Client getClient() {
        return client;
    }

    public void setClient(Client client) {
        this.client = client;
    }

    public static class Client {
        private int timeout = 15000;  // 15 seconds
        private String userAgent = "ContentAggregator/1.0";
        private int maxEntriesPerPoll = 20;
        private int connectionTimeout = 10000;  // 10 seconds

        public int getTimeout() {
            return timeout;
        }

        public void setTimeout(int timeout) {
            this.timeout = timeout;
        }

        public String getUserAgent() {
            return userAgent;
        }

        public void setUserAgent(String userAgent) {
            this.userAgent = userAgent;
        }

        public int getMaxEntriesPerPoll() {
            return maxEntriesPerPoll;
        }

        public void setMaxEntriesPerPoll(int maxEntriesPerPoll) {
            this.maxEntriesPerPoll = maxEntriesPerPoll;
        }

        public int getConnectionTimeout() {
            return connectionTimeout;
        }

        public void setConnectionTimeout(int connectionTimeout) {
            this.connectionTimeout = connectionTimeout;
        }
    }
}
