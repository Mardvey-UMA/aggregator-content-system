package com.contentagg.telegram.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

@Component
public class TelegramParserMetrics {

    private final Counter messagesProcessed;
    private final Counter messagesFailed;
    private final Counter mediaDownloaded;
    private final Timer processingTime;

    public TelegramParserMetrics(MeterRegistry registry) {
        this.messagesProcessed = registry.counter(
                "telegram.parser.messages.processed",
                "source", "telegram"
        );

        this.messagesFailed = registry.counter(
                "telegram.parser.messages.failed",
                "source", "telegram"
        );

        this.mediaDownloaded = registry.counter(
                "telegram.parser.media.downloaded",
                "source", "telegram"
        );

        this.processingTime = registry.timer(
                "telegram.parser.processing.time"
        );
    }

    public void incrementMessagesProcessed() {
        messagesProcessed.increment();
    }

    public void incrementMessagesFailed() {
        messagesFailed.increment();
    }

    public void incrementMediaDownloaded() {
        mediaDownloaded.increment();
    }

    public Timer getProcessingTimer() {
        return processingTime;
    }
}
