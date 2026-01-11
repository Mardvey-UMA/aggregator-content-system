package com.contentagg.telegram;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication(scanBasePackages = {
        "com.contentagg.telegram",
        "com.contentagg.common"
})
@EnableConfigurationProperties
public class TelegramParserApplication {

    public static void main(String[] args) {
        SpringApplication.run(TelegramParserApplication.class, args);
    }
}
