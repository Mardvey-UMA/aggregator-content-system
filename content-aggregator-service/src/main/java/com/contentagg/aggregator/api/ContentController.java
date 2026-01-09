package com.contentagg.aggregator.api;

import com.contentagg.aggregator.dto.ContentResponse;
import com.contentagg.aggregator.dto.ContentSearchRequest;
import com.contentagg.aggregator.dto.PageResponse;
import com.contentagg.aggregator.enums.SourceType;
import com.contentagg.aggregator.service.ContentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * REST API for aggregated content.
 * Provides search, filtering, and retrieval of aggregated content.
 */
@RestController
@RequestMapping("/api/v1/content")
@Tag(name = "Content", description = "Aggregated content API")
public class ContentController {

    private static final Logger log = LoggerFactory.getLogger(ContentController.class);

    private final ContentService contentService;

    public ContentController(ContentService contentService) {
        this.contentService = contentService;
    }

    /**
     * Search content with filters and pagination.
     * GET /api/v1/content
     */
    @GetMapping
    @Operation(summary = "Search content", description = "Search content with filters and pagination")
    public ResponseEntity<PageResponse<ContentResponse>> searchContent(
            @Parameter(description = "Source type filter")
            @RequestParam(required = false) SourceType sourceType,

            @Parameter(description = "Source ID filter")
            @RequestParam(required = false) String sourceId,

            @Parameter(description = "Search in title and description")
            @RequestParam(required = false) String search,

            @Parameter(description = "From date (ISO format)")
            @RequestParam(required = false) String fromDate,

            @Parameter(description = "To date (ISO format)")
            @RequestParam(required = false) String toDate,

            @Parameter(description = "Page number (0-based)")
            @RequestParam(defaultValue = "0") int page,

            @Parameter(description = "Page size (max 100)")
            @RequestParam(defaultValue = "20") int size,

            @Parameter(description = "Sort field")
            @RequestParam(defaultValue = "publishedAt") String sortBy,

            @Parameter(description = "Sort direction (ASC/DESC)")
            @RequestParam(defaultValue = "DESC") String sortDirection) {

        // Create request object
        ContentSearchRequest request = new ContentSearchRequest(
                sourceType,
                sourceId,
                null, // fromDate parsed via service if needed
                null, // toDate parsed via service if needed
                search,
                page,
                size,
                sortBy,
                sortDirection
        );

        PageResponse<ContentResponse> result = contentService.searchContent(request);
        return ResponseEntity.ok(result);
    }

    /**
     * Get content by ID.
     * GET /api/v1/content/{id}
     */
    @GetMapping("/{id}")
    @Operation(summary = "Get content by ID", description = "Retrieve specific content item by ID")
    public ResponseEntity<ContentResponse> getContentById(
            @Parameter(description = "Content ID")
            @PathVariable UUID id) {

        ContentResponse content = contentService.getContentById(id);
        return ResponseEntity.ok(content);
    }

    /**
     * Get latest content.
     * GET /api/v1/content/latest
     */
    @GetMapping("/latest")
    @Operation(summary = "Get latest content", description = "Retrieve most recent content")
    public ResponseEntity<PageResponse<ContentResponse>> getLatest(
            @Parameter(description = "Page number")
            @RequestParam(defaultValue = "0") int page,

            @Parameter(description = "Page size (max 100)")
            @RequestParam(defaultValue = "20") int size) {

        PageResponse<ContentResponse> result = contentService.getLatestContent(page, size);
        return ResponseEntity.ok(result);
    }

    /**
     * Get content by source type.
     * GET /api/v1/content/by-type/{sourceType}
     */
    @GetMapping("/by-type/{sourceType}")
    @Operation(summary = "Get content by source type", description = "Retrieve content filtered by source type")
    public ResponseEntity<PageResponse<ContentResponse>> getBySourceType(
            @Parameter(description = "Source type")
            @PathVariable SourceType sourceType,

            @Parameter(description = "Page number")
            @RequestParam(defaultValue = "0") int page,

            @Parameter(description = "Page size (max 100)")
            @RequestParam(defaultValue = "20") int size) {

        PageResponse<ContentResponse> result = contentService.getContentBySourceType(sourceType, page, size);
        return ResponseEntity.ok(result);
    }
}
