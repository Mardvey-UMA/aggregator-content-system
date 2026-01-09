package com.contentagg.parser.dto;

import java.time.Instant;
import java.util.Map;

/**
 * Response from parsing operation.
 */
public record ParseResponse(
    String taskId,
    String status,
    int itemsParsed,
    int errorsCount,
    long durationMs,
    Instant startedAt,
    Map<String, Object> details
) {
}
