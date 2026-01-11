package com.contentagg.habr.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

/**
 * DTO representing paginated list of article IDs from Habr API.
 * 
 * Response structure from endpoints like:
 * - GET /articles?user={login}&page={page}
 * - GET /companies/{alias}/articles?page={page}
 * - GET /hubs/{alias}/articles?page={page}
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class HabrArticleList {

    /**
     * List of article IDs (strings like "123456")
     */
    @JsonProperty("articleIds")
    private List<String> articleIds;

    /**
     * Alternative field name used in some responses
     */
    @JsonProperty("publicationIds")
    private List<String> publicationIds;

    /**
     * Total number of pages
     */
    @JsonProperty("pagesCount")
    private Integer pagesCount;

    /**
     * Current page number
     */
    @JsonProperty("page")
    private Integer page;

    /**
     * Get article IDs, trying both field names
     */
    public List<String> getArticleIds() {
        if (articleIds != null && !articleIds.isEmpty()) {
            return articleIds;
        }
        return publicationIds;
    }
}
