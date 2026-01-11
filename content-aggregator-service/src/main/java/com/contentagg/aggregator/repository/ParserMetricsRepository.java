package com.contentagg.aggregator.repository;

import com.contentagg.aggregator.db.tables.ParserMetrics;
import com.contentagg.aggregator.db.tables.records.ParserMetricsRecord;
import com.contentagg.aggregator.enums.SourceType;
import org.jooq.impl.DSL;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static com.contentagg.aggregator.db.tables.ParserMetrics.PARSER_METRICS;

/**
 * jOOQ repository for ParserMetrics entity.
 */
@Repository
public class ParserMetricsRepository {

    private final DSLContext dsl;

    public ParserMetricsRepository(DSLContext dsl) {
        this.dsl = dsl;
    }

    /**
     * Find metrics by source ID and date.
     */
    public Optional<ParserMetricsRecord> findBySourceIdAndDate(String sourceId, LocalDate date) {
        return dsl.selectFrom(PARSER_METRICS)
                .where(PARSER_METRICS.SOURCE_ID.eq(sourceId))
                .and(PARSER_METRICS.DATE.eq(date))
                .fetchOptional();
    }

    /**
     * Find all metrics by source ID ordered by date descending.
     */
    public List<ParserMetricsRecord> findBySourceIdOrderByDateDesc(String sourceId) {
        return dsl.selectFrom(PARSER_METRICS)
                .where(PARSER_METRICS.SOURCE_ID.eq(sourceId))
                .orderBy(PARSER_METRICS.DATE.desc())
                .fetch();
    }

    /**
     * Find all metrics by source type ordered by date descending.
     */
    public List<ParserMetricsRecord> findBySourceTypeOrderByDateDesc(SourceType sourceType) {
        return dsl.selectFrom(PARSER_METRICS)
                .where(PARSER_METRICS.SOURCE_TYPE.eq(sourceType.name()))
                .orderBy(PARSER_METRICS.DATE.desc())
                .fetch();
    }

    /**
     * Find all metrics for a specific date.
     */
    public List<ParserMetricsRecord> findByDate(LocalDate date) {
        return dsl.selectFrom(PARSER_METRICS)
                .where(PARSER_METRICS.DATE.eq(date))
                .fetch();
    }

    /**
     * Find metrics by source ID within date range.
     */
    public List<ParserMetricsRecord> findBySourceIdAndDateBetweenOrderByDateDesc(
            String sourceId,
            LocalDate startDate,
            LocalDate endDate
    ) {
        return dsl.selectFrom(PARSER_METRICS)
                .where(PARSER_METRICS.SOURCE_ID.eq(sourceId))
                .and(PARSER_METRICS.DATE.between(startDate, endDate))
                .orderBy(PARSER_METRICS.DATE.desc())
                .fetch();
    }

    /**
     * Get total posts count by source type.
     */
    public Long getTotalPostsBySourceType(SourceType sourceType) {
        var result = dsl.select(
            DSL.sum(PARSER_METRICS.POSTS_COUNT)
        ).from(PARSER_METRICS)
         .where(PARSER_METRICS.SOURCE_TYPE.eq(sourceType.name()))
         .fetchOne();

        return result.component1() != null ? result.component1().longValue() : 0L;
    }

    /**
     * Get total errors count by source type.
     */
    public Long getTotalErrorsBySourceType(SourceType sourceType) {
        var result = dsl.select(
            DSL.sum(PARSER_METRICS.ERRORS_COUNT)
        ).from(PARSER_METRICS)
         .where(PARSER_METRICS.SOURCE_TYPE.eq(sourceType.name()))
         .fetchOne();

        return result.component1() != null ? result.component1().longValue() : 0L;
    }

    /**
     * Save metrics (insert or update)
     */
    public ParserMetricsRecord save(ParserMetricsRecord record) {
        if (record.getId() == null) {
            record.setCreatedAt(LocalDateTime.now());
            dsl.attach(record);
            record.store();
            record.refresh();
            return record;
        } else {
            dsl.attach(record);
            record.update();
            record.refresh();
            return record;
        }
    }

    /**
     * Increment posts count for a source on a specific date.
     */
    public int incrementPostsCount(String sourceId, SourceType sourceType, LocalDate date) {
        Optional<ParserMetricsRecord> existing = findBySourceIdAndDate(sourceId, date);

        if (existing.isPresent()) {
            ParserMetricsRecord record = existing.get();
            record.setPostsCount(record.getPostsCount() + 1);
            dsl.attach(record);
            record.update();
            return 1;
        } else {
            ParserMetricsRecord newRecord = dsl.newRecord(ParserMetrics.PARSER_METRICS);
            newRecord.setSourceId(sourceId);
            newRecord.setSourceType(sourceType.name());
            newRecord.setDate(date);
            newRecord.setPostsCount(1);
            newRecord.setErrorsCount(0);
            newRecord.setCreatedAt(LocalDateTime.now());
            dsl.attach(newRecord);
            newRecord.store();
            return 1;
        }
    }

    /**
     * Increment errors count for a source on a specific date.
     */
    public int incrementErrorsCount(String sourceId, SourceType sourceType, LocalDate date) {
        Optional<ParserMetricsRecord> existing = findBySourceIdAndDate(sourceId, date);

        if (existing.isPresent()) {
            ParserMetricsRecord record = existing.get();
            record.setErrorsCount(record.getErrorsCount() + 1);
            dsl.attach(record);
            record.update();
            return 1;
        } else {
            ParserMetricsRecord newRecord = dsl.newRecord(ParserMetrics.PARSER_METRICS);
            newRecord.setSourceId(sourceId);
            newRecord.setSourceType(sourceType.name());
            newRecord.setDate(date);
            newRecord.setPostsCount(0);
            newRecord.setErrorsCount(1);
            newRecord.setCreatedAt(LocalDateTime.now());
            dsl.attach(newRecord);
            newRecord.store();
            return 1;
        }
    }

    /**
     * Update average processing time for a source on a specific date.
     */
    public int updateAvgProcessingTime(String sourceId, LocalDate date, Long processingTimeMs) {
        Optional<ParserMetricsRecord> existing = findBySourceIdAndDate(sourceId, date);

        if (existing.isPresent()) {
            ParserMetricsRecord record = existing.get();

            // Calculate new average
            long currentAvg = record.getAvgProcessingTimeMs() != null ? record.getAvgProcessingTimeMs() : 0L;
            int postsCount = record.getPostsCount();
            long newAvg = ((currentAvg * postsCount) + processingTimeMs) / (postsCount + 1);

            record.setAvgProcessingTimeMs((int) newAvg);
            dsl.attach(record);
            record.update();
            return 1;
        }
        return 0;
    }
}
