package com.contentagg.parser.api;

import com.contentagg.parser.dto.ParserStatusResponse;
import com.contentagg.parser.service.ParserOrchestrationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST API for parser management.
 */
@RestController
@RequestMapping("/api/v1/parser")
@Tag(name = "Parser", description = "Parser management API")
public class ParserController {

    private static final Logger log = LoggerFactory.getLogger(ParserController.class);

    private final ParserOrchestrationService orchestrationService;

    public ParserController(ParserOrchestrationService orchestrationService) {
        this.orchestrationService = orchestrationService;
    }

    /**
     * Trigger parsing for all active sources.
     */
    @PostMapping("/parse-all")
    @Operation(summary = "Parse all active sources", description = "Triggers parsing for all active sources")
    public ResponseEntity<Map<String, String>> parseAllSources() {
        log.info("Manual trigger: parse all active sources");
        orchestrationService.parseAllActiveSources();
        return ResponseEntity.accepted().body(Map.of(
            "status", "accepted",
            "message", "Parsing initiated for all active sources"
        ));
    }

    /**
     * Get parser service status.
     */
    @GetMapping("/status")
    @Operation(summary = "Get parser status", description = "Returns current parser status and metrics")
    public ResponseEntity<ParserStatusResponse> getStatus() {
        log.debug("Fetching parser status");
        Map<String, Object> status = orchestrationService.getParserStatus();

        @SuppressWarnings("unchecked")
        Map<String, Long> parsersByType = (Map<String, Long>) status.getOrDefault("parsersByType", Map.of());

        ParserStatusResponse response = new ParserStatusResponse(
            status.containsKey("error") ? "error" : "operational",
            (int) status.getOrDefault("activeSources", 0),
            parsersByType,
            (long) status.getOrDefault("totalTasks", 0L),
            status
        );

        return ResponseEntity.ok(response);
    }

    /**
     * Health check endpoint.
     */
    @GetMapping("/health")
    @Operation(summary = "Health check", description = "Check if parser service is healthy")
    public ResponseEntity<Map<String, String>> health() {
        Map<String, Object> status = orchestrationService.getParserStatus();
        boolean isHealthy = !status.containsKey("error");

        return ResponseEntity.ok(Map.of(
            "status", isHealthy ? "UP" : "DOWN",
            "service", "content-parser-service"
        ));
    }
}
