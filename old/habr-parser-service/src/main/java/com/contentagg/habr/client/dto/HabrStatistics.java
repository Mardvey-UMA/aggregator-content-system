package com.contentagg.habr.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * DTO representing article statistics
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class HabrStatistics {

    @JsonProperty("readingCount")
    private Integer readingCount;

    @JsonProperty("votesCount")
    private Integer votesCount;

    @JsonProperty("score")
    private Integer score;

    @JsonProperty("commentsCount")
    private Integer commentsCount;

    @JsonProperty("favoritesCount")
    private Integer favoritesCount;
}
