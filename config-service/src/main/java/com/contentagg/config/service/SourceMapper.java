package com.contentagg.config.service;

import com.contentagg.config.domain.Source;
import com.contentagg.config.dto.SourceRequest;
import com.contentagg.config.dto.SourceResponse;
import org.springframework.stereotype.Component;

/**
 * Mapper for converting between Source entity and DTOs.
 * Uses modern Java patterns for clean conversion.
 */
@Component
public class SourceMapper {

    /**
     * Convert SourceRequest to Source entity
     */
    public Source toEntity(SourceRequest request) {
        Source source = new Source();
        source.setSourceType(request.sourceType());
        source.setName(request.name());
        source.setUrl(request.url());
        source.setUpdateFrequencyMinutes(request.updateFrequencyMinutes());
        source.setIsActive(request.isActive());
        source.setParameters(request.parameters());
        return source;
    }

    /**
     * Update Source entity from SourceRequest
     */
    public void updateEntity(Source source, SourceRequest request) {
        source.setSourceType(request.sourceType());
        source.setName(request.name());
        source.setUrl(request.url());
        source.setUpdateFrequencyMinutes(request.updateFrequencyMinutes());
        source.setIsActive(request.isActive());
        source.setParameters(request.parameters());
    }

    /**
     * Convert Source entity to SourceResponse
     */
    public SourceResponse toResponse(Source source) {
        return new SourceResponse(
                source.getId().toString(),
                source.getSourceType(),
                source.getName(),
                source.getUrl(),
                source.getUpdateFrequencyMinutes(),
                source.getIsActive(),
                source.getParameters(),
                source.getCreatedAt(),
                source.getUpdatedAt()
        );
    }
}
