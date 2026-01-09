package com.contentagg.vcru.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * VC.ru timeline response (list of articles).
 *
 * API: GET /v2.8/timeline?subsitesIds={id}&sorting=new&lastId={lastId}&markdown=false
 * Response: { "result": { "items": [...] } }
 *
 * Reference: .claude/context/examples/vcru/vc_parser.py lines 50-81
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record VcruTimeline(
        @JsonProperty("items") List<VcruTimelineItem> items
) {
}
