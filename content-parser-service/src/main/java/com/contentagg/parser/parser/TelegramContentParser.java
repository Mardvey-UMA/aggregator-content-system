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
 * Placeholder parser for Telegram channels.
 * TODO: Implement actual Telegram TDLib integration.
 */
@Component
public class TelegramContentParser implements ContentParser {

    private static final Logger log = LoggerFactory.getLogger(TelegramContentParser.class);

    @Override
    public List<ContentParsedEvent> parse(SourceConfigResponse sourceConfig) {
        log.warn("Telegram parser not yet implemented for source: {}", sourceConfig.name());
        // TODO: Implement Telegram TDLib parsing similar to old telegram-parser-service
        return new ArrayList<>();
    }

    @Override
    public boolean supports(String sourceType) {
        return sourceType.equals(SourceType.TELEGRAM_CHANNEL.name());
    }
}
