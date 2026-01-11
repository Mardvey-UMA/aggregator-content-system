package com.contentagg.vcru.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Map;

/**
 * VC.ru content block (block-based content model).
 *
 * Block types:
 * - text: Plain text content
 * - header: Heading with level (1-6)
 * - quote: Blockquote
 * - media: Image gallery
 * - image: Single image
 * - list: Ordered/unordered list
 *
 * Reference: .claude/context/examples/vcru/vc_parser.py lines 144-172
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record VcruBlock(
        @JsonProperty("type") String type,
        @JsonProperty("data") Map<String, Object> data
) {
}
