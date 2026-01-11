package com.contentagg.parser.parser;

import com.contentagg.parser.dto.ContentParsedEvent;
import com.contentagg.parser.dto.SourceConfigResponse;

import java.util.List;

/**
 * Interface for content parsers.
 * Implementations parse content from different sources.
 */
public interface ContentParser {

    /**
     * Parse content from the given source configuration.
     *
     * @param sourceConfig The source configuration
     * @return List of parsed content events
     */
    List<ContentParsedEvent> parse(SourceConfigResponse sourceConfig);

    /**
     * Check if this parser supports the given source type.
     *
     * @param sourceType The source type
     * @return true if supported
     */
    boolean supports(String sourceType);
}
