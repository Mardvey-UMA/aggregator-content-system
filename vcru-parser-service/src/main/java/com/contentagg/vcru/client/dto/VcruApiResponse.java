package com.contentagg.vcru.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Generic VC.ru API response wrapper.
 *
 * All VC.ru API responses are wrapped in { "result": { ... } }
 *
 * @param <T> Type of the result
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record VcruApiResponse<T>(
        @JsonProperty("result") T result
) {
}
