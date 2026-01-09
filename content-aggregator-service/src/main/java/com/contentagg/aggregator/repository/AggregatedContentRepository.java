package com.contentagg.aggregator.repository;

import com.contentagg.aggregator.domain.AggregatedContent;
import com.contentagg.aggregator.enums.SourceType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

/**
 * Repository for AggregatedContent entity.
 */
@Repository
public interface AggregatedContentRepository extends JpaRepository<AggregatedContent, java.util.UUID> {

    /**
     * Check if content exists by hash (for deduplication).
     */
    boolean existsByContentHash(String contentHash);

    /**
     * Find by source type with pagination.
     */
    Page<AggregatedContent> findBySourceType(SourceType sourceType, Pageable pageable);

    /**
     * Find by source type and source ID with pagination.
     */
    Page<AggregatedContent> findBySourceTypeAndSourceId(SourceType sourceType, String sourceId, Pageable pageable);

    /**
     * Find by date range with pagination.
     */
    Page<AggregatedContent> findByPublishedAtBetween(Instant startDate, Instant endDate, Pageable pageable);

    /**
     * Search by title or description.
     */
    @Query("SELECT c FROM AggregatedContent c WHERE " +
           "LOWER(c.title) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(c.description) LIKE LOWER(CONCAT('%', :search, '%'))")
    Page<AggregatedContent> searchContent(@Param("search") String search, Pageable pageable);

    /**
     * Count by source type.
     */
    long countBySourceType(SourceType sourceType);

    /**
     * Find latest content.
     */
    Page<AggregatedContent> findByOrderByPublishedAtDesc(Pageable pageable);

    /**
     * Count content created after timestamp.
     */
    long countByCreatedAtAfter(Instant timestamp);

    /**
     * Find by content hash.
     */
    Optional<AggregatedContent> findByContentHash(String contentHash);
}
