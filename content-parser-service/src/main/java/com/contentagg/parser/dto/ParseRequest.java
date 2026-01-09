package com.contentagg.parser.dto;

import com.contentagg.parser.enums.SourceType;

import java.util.Map;

/**
 * Request to trigger parsing for a specific source.
 */
public record ParseRequest(
    String sourceId,
    SourceType sourceType,
    Map<String, String> parameters
) {
}
