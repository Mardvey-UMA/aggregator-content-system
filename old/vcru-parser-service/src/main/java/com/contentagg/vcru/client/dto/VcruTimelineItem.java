package com.contentagg.vcru.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * VC.ru timeline item (article summary).
 *
 * type: "entry" for articles
 * data: Contains article summary with id, title, etc.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record VcruTimelineItem(
        @JsonProperty("type") String type,
        @JsonProperty("data") VcruArticleSummary data
) {
}
