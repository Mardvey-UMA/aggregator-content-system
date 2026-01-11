package com.contentagg.habr.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

/**
 * DTO representing a Habr article from the API response.
 * Maps to JSON structure returned by https://habr.com/kek/v2/articles/{id}
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class HabrArticle {

    /**
     * Article ID (e.g., "123456")
     */
    @JsonProperty("id")
    private String id;

    /**
     * Article title
     */
    @JsonProperty("title")
    private String title;

    /**
     * HTML content of the article
     */
    @JsonProperty("textHtml")
    private String textHtml;

    /**
     * Publication timestamp (ISO 8601 format: "2025-11-12T08:00:00+03:00")
     */
    @JsonProperty("timePublished")
    private String timePublished;

    /**
     * Author information
     */
    @JsonProperty("author")
    private HabrAuthor author;

    /**
     * Lead data (contains cover image)
     */
    @JsonProperty("leadData")
    private HabrLeadData leadData;

    /**
     * Article statistics (views, bookmarks, etc.)
     */
    @JsonProperty("statistics")
    private HabrStatistics statistics;

    /**
     * Article tags/hubs
     */
    @JsonProperty("hubs")
    private List<HabrHub> hubs;

    /**
     * Article type (article, news, etc.)
     */
    @JsonProperty("type")
    private String type;

    /**
     * Article format (html, markdown, etc.)
     */
    @JsonProperty("format")
    private String format;

    /**
     * Article complexity level
     */
    @JsonProperty("complexity")
    private String complexity;
}
