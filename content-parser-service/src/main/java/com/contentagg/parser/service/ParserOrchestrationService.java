package com.contentagg.parser.service;

import com.contentagg.parser.db.tables.ParserTasks;
import com.contentagg.parser.db.tables.records.ParserTasksRecord;
import com.contentagg.parser.dto.ContentParsedEvent;
import com.contentagg.parser.dto.SourceConfigResponse;
import com.contentagg.parser.enums.SourceType;
import com.contentagg.parser.httpclient.ConfigServiceClient;
import com.contentagg.parser.parser.ContentParser;
import com.contentagg.parser.repository.ParserTaskRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.jooq.DSLContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Service for orchestrating content parsing from multiple sources.
 * Manages parser execution, state tracking, and Kafka publishing.
 */
@Service
public class ParserOrchestrationService {

    private static final Logger log = LoggerFactory.getLogger(ParserOrchestrationService.class);

    private final ConfigServiceClient configServiceClient;
    private final List<ContentParser> parsers;
    private final KafkaTemplate<String, ContentParsedEvent> kafkaTemplate;
    private final String contentParsedTopic;
    private final ParserTaskRepository taskRepository;
    private final MeterRegistry meterRegistry;
    private final DSLContext dsl;

    // Metrics
    private Counter contentParsedCounter;
    private Counter parseErrorsCounter;
    private Timer parseTimer;

    public ParserOrchestrationService(
            ConfigServiceClient configServiceClient,
            List<ContentParser> parsers,
            KafkaTemplate<String, ContentParsedEvent> kafkaTemplate,
            String contentParsedTopic,
            ParserTaskRepository taskRepository,
            MeterRegistry meterRegistry,
            DSLContext dsl) {
        this.configServiceClient = configServiceClient;
        this.parsers = parsers;
        this.kafkaTemplate = kafkaTemplate;
        this.contentParsedTopic = contentParsedTopic;
        this.taskRepository = taskRepository;
        this.meterRegistry = meterRegistry;
        this.dsl = dsl;

        initializeMetrics();
    }

    private void initializeMetrics() {
        contentParsedCounter = Counter.builder("parser.content.parsed")
                .description("Total content items parsed")
                .register(meterRegistry);

        parseErrorsCounter = Counter.builder("parser.errors")
                .description("Parser errors")
                .register(meterRegistry);

        parseTimer = Timer.builder("parser.duration")
                .description("Parser execution time")
                .register(meterRegistry);
    }

    /**
     * Parse content from all active sources.
     * Called by scheduler periodically.
     */
    @Async
    public void parseAllActiveSources() {
        try {
            log.info("Starting parsing for all active sources");

            // Fetch active sources from config-service
            List<SourceConfigResponse> sources = configServiceClient.getActiveSources();

            if (sources.isEmpty()) {
                log.warn("No active sources found");
                return;
            }

            log.info("Found {} active sources", sources.size());

            // Group parsers by source type for efficiency
            Map<String, List<SourceConfigResponse>> sourcesByType = sources.stream()
                    .collect(Collectors.groupingBy(s -> s.sourceType().name()));

            // Parse each source type
            for (Map.Entry<String, List<SourceConfigResponse>> entry : sourcesByType.entrySet()) {
                List<SourceConfigResponse> typeSources = entry.getValue();

                for (SourceConfigResponse source : typeSources) {
                    parseSource(source);
                }
            }

        } catch (Exception e) {
            log.error("Failed to parse active sources: {}", e.getMessage(), e);
            parseErrorsCounter.increment();
        }
    }

    /**
     * Parse content from a specific source.
     * Can be called manually for specific sources.
     */
    @Transactional
    public void parseSource(SourceConfigResponse sourceConfig) {
        Timer.Sample timer = Timer.start();

        // Create parser task record
        ParserTasksRecord task = dsl.newRecord(ParserTasks.PARSER_TASKS);
        task.setSourceId(UUID.fromString(sourceConfig.id()));
        task.setSourceType(sourceConfig.sourceType().name());
        task.setTaskType("PARSE");
        task.setStatus("RUNNING");
        task.setScheduledAt(LocalDateTime.now());
        task.setStartedAt(LocalDateTime.now());
        task.setRetryCount(0);

        try {
            log.debug("Parsing source: {} ({})", sourceConfig.name(), sourceConfig.sourceType());

            // Find appropriate parser
            ContentParser parser = findParser(sourceConfig.sourceType().name());

            if (parser == null) {
                log.error("No parser found for source type: {}", sourceConfig.sourceType());
                task.setStatus("FAILED");
                task.setErrorMessage("No parser found for source type");
                taskRepository.save(task);
                return;
            }

            // Execute parse
            List<ContentParsedEvent> events = parser.parse(sourceConfig);

            if (events.isEmpty()) {
                log.debug("No content parsed from source: {}", sourceConfig.name());
                task.setStatus("COMPLETED");
                task.setCompletedAt(LocalDateTime.now());
                taskRepository.save(task);
                return;
            }

            // Publish to Kafka
            int publishedCount = 0;
            for (ContentParsedEvent event : events) {
                try {
                    kafkaTemplate.send(contentParsedTopic, event.contentHash(), event);
                    publishedCount++;
                    contentParsedCounter.increment();
                } catch (Exception e) {
                    log.error("Failed to publish event for content {}: {}",
                            event.contentHash(), e.getMessage());
                }
            }

            log.info("Parsed and published {} items from source: {}",
                    publishedCount, sourceConfig.name());

            task.setStatus("COMPLETED");
            task.setCompletedAt(LocalDateTime.now());

        } catch (Exception e) {
            log.error("Failed to parse source {}: {}", sourceConfig.name(), e.getMessage(), e);
            task.setStatus("FAILED");
            task.setErrorMessage(e.getMessage() != null ? e.getMessage() : "Unknown error");
            parseErrorsCounter.increment();

        } finally {
            timer.stop(parseTimer);
            taskRepository.save(task);
        }
    }

    /**
     * Find parser for given source type.
     */
    private ContentParser findParser(String sourceType) {
        return parsers.stream()
                .filter(p -> p.supports(sourceType))
                .findFirst()
                .orElse(null);
    }

    /**
     * Get parser status and metrics.
     */
    public Map<String, Object> getParserStatus() {
        Map<String, Object> status = new java.util.HashMap<>();

        try {
            // Get active sources
            List<SourceConfigResponse> sources = configServiceClient.getActiveSources();
            status.put("activeSources", sources.size());

            // Get parser types
            Map<String, Long> parsersByType = sources.stream()
                    .collect(Collectors.groupingBy(s -> s.sourceType().name(),
                            Collectors.counting()));
            status.put("parsersByType", parsersByType);

            // Get recent tasks
            long completedTasks = taskRepository.count();
            status.put("totalTasks", completedTasks);

        } catch (Exception e) {
            log.error("Failed to get parser status: {}", e.getMessage(), e);
            status.put("error", e.getMessage());
        }

        return status;
    }
}
