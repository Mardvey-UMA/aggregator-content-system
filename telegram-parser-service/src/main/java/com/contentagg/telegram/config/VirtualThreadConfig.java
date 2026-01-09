package com.contentagg.telegram.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
public class VirtualThreadConfig {

    private static final Logger log = LoggerFactory.getLogger(VirtualThreadConfig.class);

    @Bean
    public ExecutorService virtualThreadExecutor() {
        ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
        log.info("Virtual Thread executor created");
        return executor;
    }
}
