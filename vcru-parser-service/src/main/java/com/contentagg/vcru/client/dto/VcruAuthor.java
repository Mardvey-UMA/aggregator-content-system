package com.contentagg.vcru.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * VC.ru article author information.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record VcruAuthor(
        @JsonProperty("id") Long id,
        @JsonProperty("name") String name,
        @JsonProperty("url") String url
) {
}
