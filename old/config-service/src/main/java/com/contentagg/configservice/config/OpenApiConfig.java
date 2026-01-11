package com.contentagg.configservice.config;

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

    @Value("${server.port:8081}")
    private int serverPort;

    @Bean
    public OpenAPI configServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Config Service API")
                        .description("Centralized configuration management service for Content Aggregation System. " +
                                "Manage parser sources including Telegram channels, Habr companies, VC.ru users, and RSS feeds.")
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
