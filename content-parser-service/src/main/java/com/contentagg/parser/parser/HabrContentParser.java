package com.contentagg.parser.parser;

import com.contentagg.parser.dto.ContentParsedEvent;
import com.contentagg.parser.dto.SourceConfigResponse;
import com.contentagg.parser.enums.SourceType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Placeholder parser for Habr sources.
 * TODO: Implement actual Habr API parsing logic.
 */
@Component
public class HabrContentParser implements ContentParser {

    private static final Logger log = LoggerFactory.getLogger(HabrContentParser.class);

    @Override
    public List<ContentParsedEvent> parse(SourceConfigResponse sourceConfig) {
        log.warn("Habr parser not yet implemented for source: {}", sourceConfig.name());
        // TODO: Implement Habr API parsing similar to old habr-parser-service
        return new ArrayList<>();
    }

    @Override
    public boolean supports(String sourceType) {
        return sourceType.equals(SourceType.HABR_COMPANY.name()) ||
               sourceType.equals(SourceType.HABR_USER.name()) ||
               sourceType.equals(SourceType.HABR_HUB.name());
    }
}
