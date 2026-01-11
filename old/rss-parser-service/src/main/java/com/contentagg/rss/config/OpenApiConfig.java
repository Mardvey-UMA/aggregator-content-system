package com.contentagg.rss.config;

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

    @Value("${server.port:8085}")
    private int serverPort;

    @Bean
    public OpenAPI rssParserOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("RSS Parser Service API")
                        .description("RSS/Atom feed parser service using Rome library. " +
                                "Fetches and parses RSS and Atom feeds from configured sources.")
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
