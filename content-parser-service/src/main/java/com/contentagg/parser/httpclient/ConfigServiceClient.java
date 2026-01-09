package com.contentagg.parser.httpclient;

import com.contentagg.parser.dto.SourceConfigResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.List;

/**
 * HTTP client for communication with config-service.
 * Retrieves active source configurations.
 */
@Component
public class ConfigServiceClient {

    private static final Logger log = LoggerFactory.getLogger(ConfigServiceClient.class);

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final String configServiceUrl;

    public ConfigServiceClient(
            RestTemplate restTemplate,
            ObjectMapper objectMapper,
            @Value("${config.service.url}") String configServiceUrl) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.configServiceUrl = configServiceUrl;
    }

    /**
     * Fetch all active sources from config-service.
     * Results are cached to avoid excessive HTTP calls.
     */
    @Cacheable(value = "sourceConfigs", unless = "#result == null")
    public List<SourceConfigResponse> getActiveSources() {
        try {
            log.debug("Fetching active sources from config-service: {}", configServiceUrl);

            String url = configServiceUrl + "/api/v1/sources?activeOnly=true";
            SourceConfigResponse[] response = restTemplate.getForObject(url, SourceConfigResponse[].class);

            if (response != null) {
                log.info("Fetched {} active sources from config-service", response.length);
                return List.of(response);
            }

            return List.of();

        } catch (Exception e) {
            log.error("Failed to fetch sources from config-service: {}", e.getMessage(), e);
            return List.of();
        }
    }

    /**
     * Fetch active sources by type.
     */
    public List<SourceConfigResponse> getActiveSourcesByType(String sourceType) {
        try {
            log.debug("Fetching active sources by type: {}", sourceType);

            String url = configServiceUrl + "/api/v1/sources/by-type/" + sourceType + "?activeOnly=true";
            SourceConfigResponse[] response = restTemplate.getForObject(url, SourceConfigResponse[].class);

            if (response != null) {
                return List.of(response);
            }

            return List.of();

        } catch (Exception e) {
            log.error("Failed to fetch sources by type {}: {}", sourceType, e.getMessage(), e);
            return List.of();
        }
    }

    /**
     * Fetch specific source by ID.
     */
    @Cacheable(value = "sourceConfig", key = "#sourceId")
    public SourceConfigResponse getSourceById(java.util.UUID sourceId) {
        try {
            log.debug("Fetching source by ID: {}", sourceId);

            String url = configServiceUrl + "/api/v1/sources/" + sourceId;
            return restTemplate.getForObject(url, SourceConfigResponse.class);

        } catch (Exception e) {
            log.error("Failed to fetch source {}: {}", sourceId, e.getMessage(), e);
            return null;
        }
    }
}
