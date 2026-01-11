package com.contentagg.aggregator.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Value("${server.port:8086}")
    private int serverPort;

    @Bean
    public OpenAPI contentAggregatorOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Content Aggregator Service API")
                        .description("Unified content processing and storage service. " +
                                "Consumes content from all parsers, performs deduplication, and stores in PostgreSQL.")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Content Aggregation Team")
                                .email("team@contentagg.com"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("https://www.apache.org/licenses/LICENSE-2.0")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:" + serverPort)
                                .description("Local development server")
                ));
    }
}
