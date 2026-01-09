package com.contentagg.vcru.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * VC.ru article with full content and blocks.
 *
 * API: GET /v1.9/entry/{article_id}
 * Response: { "result": { "id": ..., "title": "...", "blocks": [...] } }
 *
 * Reference: .claude/context/examples/vcru/vc_parser.py lines 83-102
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record VcruArticle(
        @JsonProperty("id") Long id,
        @JsonProperty("title") String title,
        @JsonProperty("date") Long date,  // Unix timestamp
        @JsonProperty("blocks") List<VcruBlock> blocks,
        @JsonProperty("author") VcruAuthor author
) {
}
