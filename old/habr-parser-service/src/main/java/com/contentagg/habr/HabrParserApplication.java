package com.contentagg.habr;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * Main entry point for Habr Parser Service.
 * 
 * Copied from telegram-parser-service/TelegramParserApplication.java
 * 
 * Scans:
 * - com.contentagg.habr (this service)
 * - com.contentagg.common (shared libraries)
 */
@SpringBootApplication(scanBasePackages = {
        "com.contentagg.habr",
        "com.contentagg.common"
})
@EnableConfigurationProperties
public class HabrParserApplication {

    public static void main(String[] args) {
        SpringApplication.run(HabrParserApplication.class, args);
    }
}
