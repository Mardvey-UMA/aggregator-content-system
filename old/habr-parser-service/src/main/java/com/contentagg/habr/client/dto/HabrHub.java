package com.contentagg.habr.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * DTO representing a hub (tag/topic)
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class HabrHub {

    @JsonProperty("alias")
    private String alias;

    @JsonProperty("title")
    private String title;

    @JsonProperty("type")
    private String type;
}
