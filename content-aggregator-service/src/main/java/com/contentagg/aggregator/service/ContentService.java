package com.contentagg.aggregator.service;

import com.contentagg.aggregator.domain.AggregatedContent;
import com.contentagg.aggregator.dto.ContentResponse;
import com.contentagg.aggregator.dto.ContentSearchRequest;
import com.contentagg.aggregator.dto.PageResponse;
import com.contentagg.aggregator.enums.SourceType;
import com.contentagg.aggregator.repository.AggregatedContentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Service for querying aggregated content.
 * Provides search, filtering, and pagination capabilities.
 */
@Service
public class ContentService {

    private static final Logger log = LoggerFactory.getLogger(ContentService.class);

    private final AggregatedContentRepository contentRepository;

    public ContentService(AggregatedContentRepository contentRepository) {
        this.contentRepository = contentRepository;
    }

    /**
     * Search content with filters and pagination.
     */
    public PageResponse<ContentResponse> searchContent(ContentSearchRequest request) {
        log.debug("Searching content: sourceType={}, sourceId={}, page={}, size={}",
                request.sourceType(), request.sourceId(), request.page(), request.size());

        // Create pageable with sorting
        Sort sort = Sort.by(
                "DESC".equalsIgnoreCase(request.sortDirection()) ? Sort.Direction.DESC : Sort.Direction.ASC,
                request.sortBy()
        );
        Pageable pageable = PageRequest.of(request.page(), request.size(), sort);

        // Query based on filters
        Page<AggregatedContent> contentPage;

        if (request.sourceType() != null && request.sourceId() != null) {
            // Filter by source type and source ID
            contentPage = contentRepository.findBySourceTypeAndSourceId(
                    request.sourceType(),
                    request.sourceId(),
                    pageable
            );
        } else if (request.sourceType() != null) {
            // Filter by source type only
            contentPage = contentRepository.findBySourceType(
                    request.sourceType(),
                    pageable
            );
        } else if (request.search() != null && !request.search().isBlank()) {
            // Full-text search
            contentPage = contentRepository.searchContent(
                    request.search(),
                    pageable
            );
        } else if (request.fromDate() != null && request.toDate() != null) {
            // Date range filter
            contentPage = contentRepository.findByPublishedAtBetween(
                    request.fromDate(),
                    request.toDate(),
                    pageable
            );
        } else {
            // Get all with pagination
            contentPage = contentRepository.findAll(pageable);
        }

        // Map to response DTOs
        var content = contentPage.getContent().stream()
                .map(this::toResponse)
                .toList();

        return PageResponse.of(
                content,
                contentPage.getNumber(),
                contentPage.getSize(),
                contentPage.getTotalElements()
        );
    }

    /**
     * Get content by ID.
     */
    @Cacheable(value = "content", key = "#id")
    public ContentResponse getContentById(UUID id) {
        log.debug("Fetching content by id: {}", id);
        AggregatedContent content = contentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Content not found: " + id));
        return toResponse(content);
    }

    /**
     * Get latest content.
     */
    public PageResponse<ContentResponse> getLatestContent(int page, int size) {
        log.debug("Fetching latest content: page={}, size={}", page, size);

        Pageable pageable = PageRequest.of(
                Math.max(0, page),
                Math.min(100, Math.max(1, size)),
                Sort.by(Sort.Direction.DESC, "publishedAt")
        );

        Page<AggregatedContent> contentPage = contentRepository.findByOrderByPublishedAtDesc(pageable);

        var content = contentPage.getContent().stream()
                .map(this::toResponse)
                .toList();

        return PageResponse.of(
                content,
                contentPage.getNumber(),
                contentPage.getSize(),
                contentPage.getTotalElements()
        );
    }

    /**
     * Get content by source type.
     */
    public PageResponse<ContentResponse> getContentBySourceType(SourceType sourceType, int page, int size) {
        log.debug("Fetching content by source type: {}", sourceType);

        Pageable pageable = PageRequest.of(
                Math.max(0, page),
                Math.min(100, Math.max(1, size)),
                Sort.by(Sort.Direction.DESC, "publishedAt")
        );

        Page<AggregatedContent> contentPage = contentRepository.findBySourceType(sourceType, pageable);

        var content = contentPage.getContent().stream()
                .map(this::toResponse)
                .toList();

        return PageResponse.of(
                content,
                contentPage.getNumber(),
                contentPage.getSize(),
                contentPage.getTotalElements()
        );
    }

    /**
     * Get total content count.
     */
    public long getTotalContentCount() {
        return contentRepository.count();
    }

    /**
     * Get content count by source type.
     */
    public long getContentCountBySourceType(SourceType sourceType) {
        return contentRepository.countBySourceType(sourceType);
    }

    /**
     * Map entity to response DTO.
     */
    private ContentResponse toResponse(AggregatedContent content) {
        return new ContentResponse(
                content.getId().toString(),
                content.getContentHash(),
                content.getTitle(),
                content.getDescription(),
                content.getSourceId(),
                content.getSourceType(),
                content.getUrl(),
                content.getPublishedAt(),
                content.getAuthor(),
                content.getMedia(),
                content.getMetadata(),
                content.getCreatedAt(),
                content.getUpdatedAt()
        );
    }
}
