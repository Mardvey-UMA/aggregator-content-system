package com.contentagg.configservice.service;
import com.contentagg.common.domain.SourceType;

import com.contentagg.configservice.domain.Source;
import com.contentagg.common.domain.SourceType;
import com.contentagg.configservice.repository.SourceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class SourceService {

    private static final Logger log = LoggerFactory.getLogger(SourceService.class);

    private final SourceRepository repository;

    public SourceService(SourceRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<Source> getAllSources() {
        log.debug("Fetching all active sources");
        return repository.findAllActive();
    }

    @Transactional(readOnly = true)
    public List<Source> getEnabledSources() {
        log.debug("Fetching enabled sources");
        return repository.findAllEnabled();
    }

    @Transactional(readOnly = true)
    public Optional<Source> getSourceById(UUID id) {
        log.debug("Fetching source by id: {}", id);
        return repository.findById(id)
            .filter(source -> !source.isDeleted());
    }

    @Transactional(readOnly = true)
    public List<Source> getSourcesByType(SourceType type) {
        log.debug("Fetching sources by type: {}", type);
        return repository.findBySourceType(type);
    }

    @Transactional(readOnly = true)
    public List<Source> getEnabledSourcesByType(SourceType type) {
        log.debug("Fetching enabled sources by type: {}", type);
        return repository.findBySourceTypeAndEnabled(type);
    }

    @Transactional
    public Source createSource(Source source) {
        log.info("Creating new source: {} of type {}", source.getSourceName(), source.getSourceType());
        validateSource(source);
        return repository.save(source);
    }

    @Transactional
    public Source updateSource(UUID id, Source updatedSource) {
        log.info("Updating source: {}", id);

        Source existing = repository.findById(id)
            .filter(s -> !s.isDeleted())
            .orElseThrow(() -> new SourceNotFoundException("Source not found: " + id));

        validateSource(updatedSource);

        existing.setSourceType(updatedSource.getSourceType());
        existing.setSourceName(updatedSource.getSourceName());
        existing.setEnabled(updatedSource.getEnabled());
        existing.setConfig(updatedSource.getConfig());

        return repository.save(existing);
    }

    @Transactional
    public void deleteSource(UUID id) {
        log.info("Soft deleting source: {}", id);

        Source source = repository.findById(id)
            .filter(s -> !s.isDeleted())
            .orElseThrow(() -> new SourceNotFoundException("Source not found: " + id));

        source.markDeleted();
        repository.save(source);
    }

    private void validateSource(Source source) {
        if (source.getConfig() == null || source.getConfig().isEmpty()) {
            throw new InvalidSourceConfigException("Source config cannot be empty");
        }
    }
}
