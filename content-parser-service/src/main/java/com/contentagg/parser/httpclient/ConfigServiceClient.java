package com.contentagg.parser.httpclient;

import com.contentagg.parser.dto.SourceConfigResponse;
import com.contentagg.parser.dto.config.ParserConfigDto;
import com.contentagg.parser.dto.response.ApiResponseDto;
import com.contentagg.parser.enums.SourceType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class ConfigServiceClient {

    private static final Logger log = LoggerFactory.getLogger(ConfigServiceClient.class);

    @Qualifier("configServiceRestTemplate")
    private final RestTemplate restTemplate;

    @Qualifier("configServiceUrl")
    private final String configServiceUrl;

    public ConfigServiceClient(
            @Qualifier("configServiceRestTemplate") RestTemplate restTemplate,
            @Qualifier("configServiceUrl") String configServiceUrl) {
        this.restTemplate = restTemplate;
        this.configServiceUrl = configServiceUrl;
    }

    // ==================== Parser Config API (NEW) ====================

    /**
     * Получить конфигурацию парсера по типу источника
     */
    public Optional<ParserConfigDto> getParserConfig(SourceType sourceType) {
        try {
            String url = String.format("%s/api/v1/parser-configs/%s", configServiceUrl, sourceType.name().toLowerCase());

            log.info("Fetching parser config from: {}", url);

            ResponseEntity<ApiResponseDto<ParserConfigDto>> response = restTemplate.exchange(
                url,
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<ApiResponseDto<ParserConfigDto>>() {}
            );

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                if (response.getBody().getSuccess()) {
                    log.info("Successfully fetched parser config for source: {}", sourceType);
                    return Optional.ofNullable(response.getBody().getData());
                } else {
                    log.warn("Config Service returned error: {}", response.getBody().getError());
                    return Optional.empty();
                }
            } else {
                log.error("Config Service returned non-2xx status: {}", response.getStatusCode());
                return Optional.empty();
            }

        } catch (RestClientException e) {
            log.error("Failed to fetch parser config for source: {}", sourceType, e);
            return Optional.empty();
        }
    }

    /**
     * Получить все конфигурации
     */
    public Optional<ParserConfigDto[]> getAllParserConfigs() {
        try {
            String url = String.format("%s/api/v1/parser-configs", configServiceUrl);

            log.info("Fetching all parser configs from: {}", url);

            ResponseEntity<ApiResponseDto<ParserConfigDto[]>> response = restTemplate.exchange(
                url,
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<ApiResponseDto<ParserConfigDto[]>>() {}
            );

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                if (response.getBody().getSuccess()) {
                    log.info("Successfully fetched all parser configs");
                    return Optional.ofNullable(response.getBody().getData());
                } else {
                    log.warn("Config Service returned error: {}", response.getBody().getError());
                    return Optional.empty();
                }
            } else {
                log.error("Config Service returned non-2xx status: {}", response.getStatusCode());
                return Optional.empty();
            }

        } catch (RestClientException e) {
            log.error("Failed to fetch all parser configs", e);
            return Optional.empty();
        }
    }

    /**
     * Проверить доступность Config Service
     */
    public boolean isHealthy() {
        try {
            String url = String.format("%s/health", configServiceUrl);
            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            return response.getStatusCode().is2xxSuccessful();
        } catch (RestClientException e) {
            log.error("Config Service is not healthy", e);
            return false;
        }
    }

    // ==================== Source Config API (OLD - for backward compatibility) ====================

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
    public SourceConfigResponse getSourceById(UUID sourceId) {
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
