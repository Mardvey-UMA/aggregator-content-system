package com.contentagg.parser.configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.RestClientException;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.http.client.BufferingClientHttpRequestFactory;

@Configuration
public class ConfigServiceClientConfig {

    @Value("${config-service.url:http://localhost:8081}")
    private String configServiceUrl;

    @Value("${config-service.connection-timeout:5000}")
    private int connectionTimeout;

    @Value("${config-service.read-timeout:10000}")
    private int readTimeout;

    @Bean
    public RestTemplate configServiceRestTemplate() {
        CloseableHttpClient httpClient = HttpClients
            .createDefault();

        HttpComponentsClientHttpRequestFactory factory =
            new HttpComponentsClientHttpRequestFactory(httpClient);

        factory.setConnectTimeout(connectionTimeout);
        factory.setReadTimeout(readTimeout);

        BufferingClientHttpRequestFactory bufferingFactory =
            new BufferingClientHttpRequestFactory(factory);

        return new RestTemplate(bufferingFactory);
    }

    @Bean
    public String configServiceUrl() {
        return configServiceUrl;
    }
}
