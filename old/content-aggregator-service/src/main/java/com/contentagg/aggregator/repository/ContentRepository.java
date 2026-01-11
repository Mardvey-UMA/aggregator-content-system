package com.contentagg.aggregator.repository;

import com.contentagg.aggregator.domain.UnifiedContent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for unified content storage.
 * Provides deduplication checks and full-text search capabilities.
 */
@Repository
public interface ContentRepository extends JpaRepository<UnifiedContent, UUID> {

    /**
     * Count all content by source type.
     *
     * @return List of source type and count pairs
     */
    @Query(value = """
        SELECT source_type, COUNT(*) as count
        FROM unified_content
        GROUP BY source_type
        ORDER BY count DESC
        """, nativeQuery = true)
    List<Object[]> countBySourceType();

    /**
     * Count total content records.
     *
     * @return total count
     */
    @Query("SELECT COUNT(c) FROM UnifiedContent c")
    long countTotal();

    /**
     * Count content created after a given timestamp.
     *
     * @param since timestamp
     * @return count of records created after the timestamp
     */
    @Query("SELECT COUNT(c) FROM UnifiedContent c WHERE c.createdAt > :since")
    long countCreatedSince(@Param("since") Instant since);

    /**
     * Get latest content ordered by creation time.
     *
     * @param limit number of records to return
     * @return list of latest content
     */
    @Query(value = """
        SELECT * FROM unified_content
        ORDER BY created_at DESC
        LIMIT :limit
        """, nativeQuery = true)
    List<UnifiedContent> findLatest(@Param("limit") int limit);

    /**
     * Find content by its SHA-256 hash.
     * Used for deduplication checks.
     *
     * @param contentHash SHA-256 hash of the content
     * @return Optional containing the content if found
     */
    Optional<UnifiedContent> findByContentHash(String contentHash);

    /**
     * Check if content with given hash already exists.
     * More efficient than findByContentHash when only existence check is needed.
     *
     * @param contentHash SHA-256 hash of the content
     * @return true if content exists, false otherwise
     */
    boolean existsByContentHash(String contentHash);

    /**
     * Update the full-text search vector for a specific content record.
     * This is automatically done by database trigger on INSERT/UPDATE,
     * but can be manually invoked if needed.
     *
     * @param id UUID of the content record
     */
    @Modifying
    @Query(value = """
        UPDATE unified_content
        SET content_vector = to_tsvector('russian', coalesce(title, '') || ' ' || coalesce(content, ''))
        WHERE id = :id
        """, nativeQuery = true)
    void updateFullTextIndex(@Param("id") UUID id);
}
