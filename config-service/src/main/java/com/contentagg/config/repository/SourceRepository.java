package com.contentagg.config.repository;

import com.contentagg.config.domain.Source;
import com.contentagg.config.enums.SourceType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for Source entity.
 * Provides database operations for source configurations.
 */
@Repository
public interface SourceRepository extends JpaRepository<Source, UUID> {

    /**
     * Find all active sources (isActive = true)
     */
    @Query("SELECT s FROM Source s WHERE s.isActive = true")
    List<Source> findActive();

    /**
     * Find all sources of a specific type
     */
    @Query("SELECT s FROM Source s WHERE s.sourceType = :type")
    List<Source> findByType(@Param("type") SourceType type);

    /**
     * Find active sources of a specific type
     */
    @Query("SELECT s FROM Source s WHERE s.sourceType = :type AND s.isActive = true")
    List<Source> findActiveByType(@Param("type") SourceType type);

    /**
     * Find source by type and name
     */
    @Query("SELECT s FROM Source s WHERE s.sourceType = :type AND s.name = :name")
    Optional<Source> findByTypeAndName(@Param("type") SourceType type, @Param("name") String name);

    /**
     * Check if source exists by type and name
     */
    @Query("SELECT CASE WHEN COUNT(s) > 0 THEN true ELSE false END FROM Source s WHERE s.sourceType = :type AND s.name = :name")
    boolean existsByTypeAndName(@Param("type") SourceType type, @Param("name") String name);

    /**
     * Find sources that need to be updated based on their update frequency
     */
    @Query(value = """
        SELECT * FROM sources
        WHERE is_active = true
        AND updated_at < NOW() - (update_frequency_minutes * INTERVAL '1 minute')
        ORDER BY updated_at ASC
    """, nativeQuery = true)
    List<Source> findSourcesNeedingUpdate();
}
