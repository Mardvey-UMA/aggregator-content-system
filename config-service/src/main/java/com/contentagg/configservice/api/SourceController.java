package com.contentagg.configservice.api;
import com.contentagg.common.domain.SourceType;

import com.contentagg.configservice.domain.Source;
import com.contentagg.common.domain.SourceType;
import com.contentagg.configservice.service.SourceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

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
    @Operation(summary = "List all sources")
    public ResponseEntity<List<Source>> getAllSources(
            @RequestParam(required = false, defaultValue = "false") boolean enabledOnly) {

        log.debug("GET /api/v1/sources?enabledOnly={}", enabledOnly);

        List<Source> sources = enabledOnly
            ? sourceService.getEnabledSources()
            : sourceService.getAllSources();

        return ResponseEntity.ok(sources);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get source by ID")
    public ResponseEntity<Source> getSourceById(@PathVariable UUID id) {
        log.debug("GET /api/v1/sources/{}", id);

        return sourceService.getSourceById(id)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/by-type/{type}")
    @Operation(summary = "Get sources by type")
    public ResponseEntity<List<Source>> getSourcesByType(
            @PathVariable SourceType type,
            @RequestParam(required = false, defaultValue = "false") boolean enabledOnly) {

        log.debug("GET /api/v1/sources/by-type/{}?enabledOnly={}", type, enabledOnly);

        List<Source> sources = enabledOnly
            ? sourceService.getEnabledSourcesByType(type)
            : sourceService.getSourcesByType(type);

        return ResponseEntity.ok(sources);
    }

    @PostMapping
    @Operation(summary = "Create new source")
    public ResponseEntity<Source> createSource(@Valid @RequestBody Source source) {
        log.info("POST /api/v1/sources - Creating source: {}", source.getSourceName());

        Source created = sourceService.createSource(source);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update source")
    public ResponseEntity<Source> updateSource(
            @PathVariable UUID id,
            @Valid @RequestBody Source source) {

        log.info("PUT /api/v1/sources/{}", id);

        Source updated = sourceService.updateSource(id, source);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete source (soft delete)")
    public ResponseEntity<Void> deleteSource(@PathVariable UUID id) {
        log.info("DELETE /api/v1/sources/{}", id);

        sourceService.deleteSource(id);
        return ResponseEntity.noContent().build();
    }
}
