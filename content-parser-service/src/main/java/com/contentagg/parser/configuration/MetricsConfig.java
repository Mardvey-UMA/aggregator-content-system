package com.contentagg.parser.configuration;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.config.MeterRegistryConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Micrometer metrics configuration.
 */
@Configuration
public class MetricsConfig {

    @Bean
    public MeterRegistryConfigurer metricsCommonTags() {
        return new MeterRegistryConfigurer();
    }

    public static class MeterRegistryConfigurer {
        public void configure(MeterRegistry registry) {
            registry.config().commonTags(
                "service", "content-parser-service",
                "application", "content-aggregation-system"
            );
        }
    }
}
