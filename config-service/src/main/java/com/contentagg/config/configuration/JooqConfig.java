package com.contentagg.config.configuration;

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
 * jOOQ configuration for config-service.
 *
 * Настройка jOOQ с PostgreSQL диалектом и оптимизированными settings.
 */
@Configuration
public class JooqConfig {

    /**
     * Настройки jOOQ для оптимизации производительности.
     *
     * - fetchSize: 1000 - оптимальный размер для PostgreSQL
     * - batchSize: 100 - размер для batch операций
     */
    @Bean
    public Settings jooqSettings() {
        return new Settings()
                .withFetchSize(1000)
                .withBatchSize(100);
    }

    /**
     * ConnectionProvider на основе DataSource.
     * Интегрируется с HikariCP connection pool.
     */
    @Bean
    public DataSourceConnectionProvider connectionProvider(DataSource dataSource) {
        return new DataSourceConnectionProvider(dataSource);
    }

    /**
     * Основная конфигурация jOOQ.
     *
     * - PostgreSQL диалект
     * - ConnectionProvider из HikariCP
     * - Optimized settings
     */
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

    /**
     * DSLContext bean для использования в репозиториях.
     *
     * Автоматически внедряется Spring во все конструкторы с DSLContext параметром.
     */
    @Bean
    public DSLContext dslContext(org.jooq.Configuration configuration) {
        return new DefaultDSLContext(configuration);
    }
}
