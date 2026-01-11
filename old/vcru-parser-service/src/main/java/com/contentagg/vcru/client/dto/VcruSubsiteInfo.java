package com.contentagg.vcru.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * VC.ru subsite (user/company) information.
 *
 * API: GET /v2.7/subsite?uri={username}&markdown=false
 * Response: { "result": { "id": 123456, "name": "...", "url": "..." } }
 *
 * Reference: .claude/context/examples/vcru/vc_parser.py lines 26-48
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record VcruSubsiteInfo(
        @JsonProperty("id") Long id,
        @JsonProperty("name") String name,
        @JsonProperty("url") String url,
        @JsonProperty("type") Integer type
) {
}
