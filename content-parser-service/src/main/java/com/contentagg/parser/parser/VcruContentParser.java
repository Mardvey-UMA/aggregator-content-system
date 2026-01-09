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
 * Placeholder parser for VC.ru sources.
 * TODO: Implement actual VC.ru scraping logic.
 */
@Component
public class VcruContentParser implements ContentParser {

    private static final Logger log = LoggerFactory.getLogger(VcruContentParser.class);

    @Override
    public List<ContentParsedEvent> parse(SourceConfigResponse sourceConfig) {
        log.warn("VC.ru parser not yet implemented for source: {}", sourceConfig.name());
        // TODO: Implement VC.ru scraping similar to old vcru-parser-service
        return new ArrayList<>();
    }

    @Override
    public boolean supports(String sourceType) {
        return sourceType.equals(SourceType.VCRU_NEWS.name()) ||
               sourceType.equals(SourceType.VCRU_ARTICLE.name());
    }
}
