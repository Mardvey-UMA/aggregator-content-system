package com.contentagg.config.service;

import com.contentagg.config.domain.Source;
import com.contentagg.config.dto.SourceRequest;
import com.contentagg.config.dto.SourceResponse;
import com.contentagg.config.dto.SourceUpdateEvent;
import com.contentagg.config.enums.SourceType;
import com.contentagg.config.exception.InvalidSourceException;
import com.contentagg.config.exception.SourceNotFoundException;
import com.contentagg.config.repository.SourceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Service for managing source configurations.
 * Implements business logic for CRUD operations and publishes events to Kafka.
 */
@Service
public class SourceService {

    private static final Logger log = LoggerFactory.getLogger(SourceService.class);

    private final SourceRepository repository;
    private final KafkaEventPublisher eventPublisher;
    private final SourceMapper mapper;

    public SourceService(SourceRepository repository, KafkaEventPublisher eventPublisher, SourceMapper mapper) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
        this.mapper = mapper;
    }

    /**
     * Get all sources
     */
    @Transactional(readOnly = true)
    @Cacheable("sources")
    public List<SourceResponse> getAllSources() {
        log.debug("Fetching all sources");
        return repository.findAll().stream()
                .map(mapper::toResponse)
                .toList();
    }

    /**
     * Get active sources only
     */
    @Transactional(readOnly = true)
    public List<SourceResponse> getActiveSources() {
        log.debug("Fetching active sources");
        return repository.findActive().stream()
                .map(mapper::toResponse)
                .toList();
    }

    /**
     * Get sources by type
     */
    @Transactional(readOnly = true)
    public List<SourceResponse> getSourcesByType(SourceType type) {
        log.debug("Fetching sources by type: {}", type);
        return repository.findByType(type).stream()
                .map(mapper::toResponse)
                .toList();
    }

    /**
     * Get active sources by type
     */
    @Transactional(readOnly = true)
    public List<SourceResponse> getActiveSourcesByType(SourceType type) {
        log.debug("Fetching active sources by type: {}", type);
        return repository.findActiveByType(type).stream()
                .map(mapper::toResponse)
                .toList();
    }

    /**
     * Get source by ID
     */
    @Transactional(readOnly = true)
    public SourceResponse getSourceById(UUID id) {
        log.debug("Fetching source by id: {}", id);
        Source source = repository.findById(id)
                .orElseThrow(() -> new SourceNotFoundException(id.toString()));
        return mapper.toResponse(source);
    }

    /**
     * Create new source
     */
    @Transactional
    @CacheEvict(value = "sources", allEntries = true)
    public SourceResponse createSource(SourceRequest request) {
        log.info("Creating new source: {} of type {}", request.name(), request.sourceType());

        // Validate
        validateSourceRequest(request);

        // Check for duplicate
        if (repository.existsByTypeAndName(request.sourceType(), request.name())) {
            throw new InvalidSourceException(
                    "Source with type '" + request.sourceType() + "' and name '" + request.name() + "' already exists"
            );
        }

        // Create entity
        Source source = mapper.toEntity(request);
        Source saved = repository.save(source);

        // Publish event
        SourceUpdateEvent event = new SourceUpdateEvent(
                saved.getId().toString(),
                SourceUpdateEvent.SourceEventType.CREATED,
                saved.getSourceType(),
                saved.getName(),
                saved.getIsActive(),
                null
        );
        eventPublisher.publishSourceEvent(event);

        log.info("Created source: {}", saved.getId());
        return mapper.toResponse(saved);
    }

    /**
     * Update existing source
     */
    @Transactional
    @CacheEvict(value = "sources", allEntries = true)
    public SourceResponse updateSource(UUID id, SourceRequest request) {
        log.info("Updating source: {}", id);

        // Validate
        validateSourceRequest(request);

        // Get existing
        Source existing = repository.findById(id)
                .orElseThrow(() -> new SourceNotFoundException(id.toString()));

        // Check for duplicate (excluding current)
        repository.findByTypeAndName(request.sourceType(), request.name())
                .ifPresent(source -> {
                    if (!source.getId().equals(id)) {
                        throw new InvalidSourceException(
                                "Source with type '" + request.sourceType() + "' and name '" + request.name() + "' already exists"
                        );
                    }
                });

        // Update fields
        mapper.updateEntity(existing, request);
        Source updated = repository.save(existing);

        // Publish event
        SourceUpdateEvent event = new SourceUpdateEvent(
                updated.getId().toString(),
                SourceUpdateEvent.SourceEventType.UPDATED,
                updated.getSourceType(),
                updated.getName(),
                updated.getIsActive(),
                null
        );
        eventPublisher.publishSourceEvent(event);

        log.info("Updated source: {}", updated.getId());
        return mapper.toResponse(updated);
    }

    /**
     * Delete source
     */
    @Transactional
    @CacheEvict(value = "sources", allEntries = true)
    public void deleteSource(UUID id) {
        log.info("Deleting source: {}", id);

        Source source = repository.findById(id)
                .orElseThrow(() -> new SourceNotFoundException(id.toString()));

        repository.deleteById(source.getId());

        // Publish event
        SourceUpdateEvent event = new SourceUpdateEvent(
                source.getId().toString(),
                SourceUpdateEvent.SourceEventType.DELETED,
                source.getSourceType(),
                source.getName(),
                false,
                null
        );
        eventPublisher.publishSourceEvent(event);

        log.info("Deleted source: {}", id);
    }

    /**
     * Get sources that need to be updated based on their update frequency
     */
    @Transactional(readOnly = true)
    public List<SourceResponse> getSourcesNeedingUpdate() {
        log.debug("Fetching sources needing update");
        return repository.findSourcesNeedingUpdate().stream()
                .map(mapper::toResponse)
                .toList();
    }

    /**
     * Validate source request
     */
    private void validateSourceRequest(SourceRequest request) {
        // Validate parameters are not empty
        if (request.parameters() == null || request.parameters().isEmpty()) {
            throw new InvalidSourceException("Source parameters cannot be empty");
        }

        // Type-specific validation using pattern matching (Java 21+ feature)
        switch (request.sourceType()) {
            case TELEGRAM_CHANNEL -> validateTelegramParams(request);
            case HABR_COMPANY, HABR_USER, HABR_HUB -> validateHabrParams(request);
            case VCRU_NEWS, VCRU_ARTICLE -> validateVcruParams(request);
            case RSS_FEED -> validateRssParams(request);
        }
    }

    private void validateTelegramParams(SourceRequest request) {
        // Telegram requires channel username in parameters
        if (!request.parameters().containsKey("channelUsername")) {
            throw new InvalidSourceException("Telegram source requires 'channelUsername' parameter");
        }
    }

    private void validateHabrParams(SourceRequest request) {
        // Habr requires appropriate identifier based on type
        String requiredKey = switch (request.sourceType()) {
            case HABR_COMPANY -> "companyAlias";
            case HABR_USER -> "userLogin";
            case HABR_HUB -> "hubAlias";
            default -> null;
        };

        if (requiredKey != null && !request.parameters().containsKey(requiredKey)) {
            throw new InvalidSourceException("Habr source requires '" + requiredKey + "' parameter");
        }
    }

    private void validateVcruParams(SourceRequest request) {
        // VC.ru may require URL or specific parameters
        if (request.url() == null || request.url().isBlank()) {
            throw new InvalidSourceException("VC.ru source requires URL");
        }
    }

    private void validateRssParams(SourceRequest request) {
        // RSS requires URL
        if (request.url() == null || request.url().isBlank()) {
            throw new InvalidSourceException("RSS feed requires URL");
        }
    }
}
