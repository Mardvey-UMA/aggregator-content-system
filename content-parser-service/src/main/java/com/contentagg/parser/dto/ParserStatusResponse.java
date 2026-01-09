package com.contentagg.parser.dto;

import java.util.Map;

/**
 * Parser service status response.
 */
public record ParserStatusResponse(
    String status,
    int activeSources,
    Map<String, Long> parsersByType,
    long totalTasks,
    Map<String, Object> metrics
) {
}
