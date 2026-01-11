package com.contentagg.vcru.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * VC.ru API configuration properties.
 *
 * Binds to vcru.* properties in application.yml
 */
@ConfigurationProperties(prefix = "vcru")
public record VcruProperties(
        Api api,
        Html html
) {
    public record Api(
            String baseUrl,
            Duration timeout,
            int rateLimit
    ) {}

    public record Html(
            String userAgent,
            Duration timeout
    ) {}
}
