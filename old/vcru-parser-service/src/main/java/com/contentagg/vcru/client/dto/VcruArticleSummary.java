package com.contentagg.vcru.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * VC.ru article summary from timeline.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record VcruArticleSummary(
        @JsonProperty("id") Long id,
        @JsonProperty("title") String title,
        @JsonProperty("date") Long date
) {
}
