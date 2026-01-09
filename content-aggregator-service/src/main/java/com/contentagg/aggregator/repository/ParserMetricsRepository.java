package com.contentagg.aggregator.repository;

import com.contentagg.aggregator.domain.ParserMetrics;
import com.contentagg.aggregator.dto.SourceMetricsSummary;
import com.contentagg.aggregator.enums.SourceType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Repository for ParserMetrics entity.
 */
@Repository
public interface ParserMetricsRepository extends JpaRepository<ParserMetrics, java.util.UUID> {

    /**
     * Find metrics by source ID and date.
     */
    Optional<ParserMetrics> findBySourceIdAndDate(String sourceId, LocalDate date);

    /**
     * Find all metrics by source ID ordered by date descending.
     */
    List<ParserMetrics> findBySourceIdOrderByDateDesc(String sourceId);

    /**
     * Find all metrics by source type ordered by date descending.
     */
    List<ParserMetrics> findBySourceTypeOrderByDateDesc(SourceType sourceType);

    /**
     * Find all metrics for a specific date.
     */
    List<ParserMetrics> findByDate(LocalDate date);

    /**
     * Find metrics by source ID within date range.
     */
    List<ParserMetrics> findBySourceIdAndDateBetweenOrderByDateDesc(
            String sourceId,
            LocalDate startDate,
            LocalDate endDate
    );

    /**
     * Get aggregated metrics by source.
     */
    @Query("SELECT new com.contentagg.aggregator.dto.SourceMetricsSummary(" +
           "m.sourceId, m.sourceType, " +
           "SUM(m.postsCount), SUM(m.errorsCount), AVG(m.avgProcessingTimeMs)) " +
           "FROM ParserMetrics m " +
           "WHERE m.sourceId = :sourceId " +
           "GROUP BY m.sourceId, m.sourceType")
    Optional<SourceMetricsSummary> getAggregatedMetricsBySource(@Param("sourceId") String sourceId);

    /**
     * Get total posts count by source type.
     */
    @Query("SELECT SUM(m.postsCount) FROM ParserMetrics m WHERE m.sourceType = :sourceType")
    Long getTotalPostsBySourceType(@Param("sourceType") SourceType sourceType);

    /**
     * Get total errors count by source type.
     */
    @Query("SELECT SUM(m.errorsCount) FROM ParserMetrics m WHERE m.sourceType = :sourceType")
    Long getTotalErrorsBySourceType(@Param("sourceType") SourceType sourceType);
}
