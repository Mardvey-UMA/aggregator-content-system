package com.contentagg.parser;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Main application class for Content Parser Service.
 * Unified service for parsing content from all sources (Habr, RSS, Telegram, VC.ru).
 */
@SpringBootApplication
@EnableCaching
@EnableScheduling
public class ContentParserServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ContentParserServiceApplication.class, args);
    }
}
