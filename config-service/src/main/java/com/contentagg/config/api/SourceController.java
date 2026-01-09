package com.contentagg.config.api;

import com.contentagg.config.dto.SourceRequest;
import com.contentagg.config.dto.SourceResponse;
import com.contentagg.config.enums.SourceType;
import com.contentagg.config.service.SourceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for managing content source configurations.
 * Provides CRUD operations for sources with automatic Kafka event publishing.
 *
 * All endpoint paths follow RESTful conventions.
 * Kafka topic names are configured in application.yaml - NO HARDCODED TOPICS!
 */
@RestController
@RequestMapping("/api/v1/sources")
@Tag(name = "Sources", description = "Source configuration management API")
public class SourceController {

    private static final Logger log = LoggerFactory.getLogger(SourceController.class);

    private final SourceService sourceService;

    public SourceController(SourceService sourceService) {
        this.sourceService = sourceService;
    }

    @GetMapping
    @Operation(summary = "List all sources", description = "Returns all sources or only active ones based on query parameter")
    public ResponseEntity<List<SourceResponse>> getAllSources(
            @Parameter(description = "Return only active sources")
            @RequestParam(required = false, defaultValue = "false") boolean activeOnly) {

        log.debug("GET /api/v1/sources?activeOnly={}", activeOnly);

        List<SourceResponse> sources = activeOnly
                ? sourceService.getActiveSources()
                : sourceService.getAllSources();

        return ResponseEntity.ok(sources);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get source by ID", description = "Returns a single source by its UUID")
    public ResponseEntity<SourceResponse> getSourceById(
            @Parameter(description = "Source UUID", required = true)
            @PathVariable UUID id) {

        log.debug("GET /api/v1/sources/{}", id);
        SourceResponse source = sourceService.getSourceById(id);
        return ResponseEntity.ok(source);
    }

    @GetMapping("/by-type/{type}")
    @Operation(summary = "Get sources by type", description = "Returns all sources of a specific type")
    public ResponseEntity<List<SourceResponse>> getSourcesByType(
            @Parameter(description = "Source type", required = true)
            @PathVariable SourceType type,
            @Parameter(description = "Return only active sources")
            @RequestParam(required = false, defaultValue = "false") boolean activeOnly) {

        log.debug("GET /api/v1/sources/by-type/{}?activeOnly={}", type, activeOnly);

        List<SourceResponse> sources = activeOnly
                ? sourceService.getActiveSourcesByType(type)
                : sourceService.getSourcesByType(type);

        return ResponseEntity.ok(sources);
    }

    @PostMapping
    @Operation(summary = "Create new source", description = "Creates a new source configuration and publishes Kafka event")
    public ResponseEntity<SourceResponse> createSource(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Source configuration", required = true)
            @Valid @RequestBody SourceRequest request) {

        log.info("POST /api/v1/sources - Creating source: {} of type {}", request.name(), request.sourceType());

        SourceResponse created = sourceService.createSource(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update source", description = "Updates an existing source and publishes Kafka event")
    public ResponseEntity<SourceResponse> updateSource(
            @Parameter(description = "Source UUID", required = true)
            @PathVariable UUID id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Updated source configuration", required = true)
            @Valid @RequestBody SourceRequest request) {

        log.info("PUT /api/v1/sources/{}", id);

        SourceResponse updated = sourceService.updateSource(id, request);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete source", description = "Deletes a source configuration and publishes Kafka event")
    public ResponseEntity<Void> deleteSource(
            @Parameter(description = "Source UUID", required = true)
            @PathVariable UUID id) {

        log.info("DELETE /api/v1/sources/{}", id);

        sourceService.deleteSource(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/needs-update")
    @Operation(summary = "Get sources needing update", description = "Returns sources that need to be refreshed based on update frequency")
    public ResponseEntity<List<SourceResponse>> getSourcesNeedingUpdate() {
        log.debug("GET /api/v1/sources/needs-update");

        List<SourceResponse> sources = sourceService.getSourcesNeedingUpdate();
        return ResponseEntity.ok(sources);
    }
}
