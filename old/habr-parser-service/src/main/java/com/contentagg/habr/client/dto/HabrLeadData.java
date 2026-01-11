package com.contentagg.habr.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * DTO representing lead data (cover image and text preview)
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class HabrLeadData {

    @JsonProperty("textHtml")
    private String textHtml;

    @JsonProperty("image")
    private HabrImage image;

    /**
     * Nested DTO for image information
     */
    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class HabrImage {

        @JsonProperty("url")
        private String url;

        @JsonProperty("fit")
        private String fit;
    }
}
