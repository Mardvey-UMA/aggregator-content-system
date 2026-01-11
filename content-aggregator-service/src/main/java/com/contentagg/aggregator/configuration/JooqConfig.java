package com.contentagg.aggregator.configuration;

import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.conf.Settings;
import org.jooq.impl.DataSourceConnectionProvider;
import org.jooq.impl.DefaultConfiguration;
import org.jooq.impl.DefaultDSLContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

/**
 * jOOQ configuration for content-aggregator-service.
 */
@Configuration
public class JooqConfig {

    @Bean
    public Settings jooqSettings() {
        return new Settings()
                .withFetchSize(1000)
                .withBatchSize(100);
    }

    @Bean
    public DataSourceConnectionProvider connectionProvider(DataSource dataSource) {
        return new DataSourceConnectionProvider(dataSource);
    }

    @Bean
    public org.jooq.Configuration jooqConfiguration(
            DataSourceConnectionProvider connectionProvider,
            Settings settings
    ) {
        return new DefaultConfiguration()
                .set(SQLDialect.POSTGRES)
                .set(connectionProvider)
                .set(settings);
    }

    @Bean
    public DSLContext dslContext(org.jooq.Configuration configuration) {
        return new DefaultDSLContext(configuration);
    }
}
