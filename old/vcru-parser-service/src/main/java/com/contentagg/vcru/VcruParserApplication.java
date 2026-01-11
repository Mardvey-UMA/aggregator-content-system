package com.contentagg.vcru;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * Main entry point for Vcru Parser Service.
 * 
 * Copied from telegram-parser-service/TelegramParserApplication.java
 * 
 * Scans:
 * - com.contentagg.vcru (this service)
 * - com.contentagg.common (shared libraries)
 */
@SpringBootApplication(scanBasePackages = {
        "com.contentagg.vcru",
        "com.contentagg.common"
})
@EnableConfigurationProperties
public class VcruParserApplication {

    public static void main(String[] args) {
        SpringApplication.run(VcruParserApplication.class, args);
    }
}
