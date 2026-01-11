package com.contentagg.aggregator.repository;

import com.contentagg.aggregator.db.tables.AggregatedContent;
import com.contentagg.aggregator.db.tables.records.AggregatedContentRecord;
import com.contentagg.aggregator.enums.SourceType;
import org.jooq.DSLContext;
import org.jooq.Result;
import org.jooq.impl.DSL;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.contentagg.aggregator.db.tables.AggregatedContent.AGGREGATED_CONTENT;

/**
 * jOOQ repository for AggregatedContent entity.
 */
@Repository
public class AggregatedContentRepository {

    private final DSLContext dsl;

    public AggregatedContentRepository(DSLContext dsl) {
        this.dsl = dsl;
    }

    /**
     * Check if content exists by hash (for deduplication).
     */
    public boolean existsByContentHash(String contentHash) {
        return dsl.fetchExists(
            dsl.selectFrom(AGGREGATED_CONTENT)
               .where(AGGREGATED_CONTENT.CONTENT_HASH.eq(contentHash))
        );
    }

    /**
     * Find by source type with pagination.
     */
    public Page<AggregatedContentRecord> findBySourceType(SourceType sourceType, Pageable pageable) {
        List<AggregatedContentRecord> records = dsl.selectFrom(AGGREGATED_CONTENT)
                .where(AGGREGATED_CONTENT.SOURCE_TYPE.eq(sourceType.name()))
                .orderBy(AGGREGATED_CONTENT.PUBLISHED_AT.desc())
                .limit(pageable.getPageSize())
                .offset(pageable.getOffset())
                .fetch();

        long total = dsl.fetchCount(
            dsl.selectFrom(AGGREGATED_CONTENT)
               .where(AGGREGATED_CONTENT.SOURCE_TYPE.eq(sourceType.name()))
        );

        return new PageImpl<>(records, pageable, total);
    }

    /**
     * Find by source type and source ID with pagination.
     */
    public Page<AggregatedContentRecord> findBySourceTypeAndSourceId(
            SourceType sourceType, String sourceId, Pageable pageable) {
        List<AggregatedContentRecord> records = dsl.selectFrom(AGGREGATED_CONTENT)
                .where(AGGREGATED_CONTENT.SOURCE_TYPE.eq(sourceType.name()))
                .and(AGGREGATED_CONTENT.SOURCE_ID.eq(sourceId))
                .orderBy(AGGREGATED_CONTENT.PUBLISHED_AT.desc())
                .limit(pageable.getPageSize())
                .offset(pageable.getOffset())
                .fetch();

        long total = dsl.fetchCount(
            dsl.selectFrom(AGGREGATED_CONTENT)
               .where(AGGREGATED_CONTENT.SOURCE_TYPE.eq(sourceType.name()))
               .and(AGGREGATED_CONTENT.SOURCE_ID.eq(sourceId))
        );

        return new PageImpl<>(records, pageable, total);
    }

    /**
     * Find by date range with pagination.
     */
    public Page<AggregatedContentRecord> findByPublishedAtBetween(
            Instant startDate, Instant endDate, Pageable pageable) {
        List<AggregatedContentRecord> records = dsl.selectFrom(AGGREGATED_CONTENT)
                .where(AGGREGATED_CONTENT.PUBLISHED_AT.between(startDate, endDate))
                .orderBy(AGGREGATED_CONTENT.PUBLISHED_AT.desc())
                .limit(pageable.getPageSize())
                .offset(pageable.getOffset())
                .fetch();

        long total = dsl.fetchCount(
            dsl.selectFrom(AGGREGATED_CONTENT)
               .where(AGGREGATED_CONTENT.PUBLISHED_AT.between(startDate, endDate))
        );

        return new PageImpl<>(records, pageable, total);
    }

    /**
     * Search by title or description.
     */
    public Page<AggregatedContentRecord> searchContent(String search, Pageable pageable) {
        String searchPattern = "%" + search.toLowerCase() + "%";

        List<AggregatedContentRecord> records = dsl.selectFrom(AGGREGATED_CONTENT)
                .where(DSL.or(
                    AGGREGATED_CONTENT.TITLE.likeIgnoreCase(searchPattern),
                    AGGREGATED_CONTENT.DESCRIPTION.likeIgnoreCase(searchPattern)
                ))
                .orderBy(AGGREGATED_CONTENT.PUBLISHED_AT.desc())
                .limit(pageable.getPageSize())
                .offset(pageable.getOffset())
                .fetch();

        long total = dsl.fetchCount(
            dsl.selectFrom(AGGREGATED_CONTENT)
               .where(DSL.or(
                   AGGREGATED_CONTENT.TITLE.likeIgnoreCase(searchPattern),
                   AGGREGATED_CONTENT.DESCRIPTION.likeIgnoreCase(searchPattern)
               ))
        );

        return new PageImpl<>(records, pageable, total);
    }

    /**
     * Count by source type.
     */
    public long countBySourceType(SourceType sourceType) {
        return dsl.fetchCount(
            dsl.selectFrom(AGGREGATED_CONTENT)
               .where(AGGREGATED_CONTENT.SOURCE_TYPE.eq(sourceType.name()))
        );
    }

    /**
     * Find latest content.
     */
    public Page<AggregatedContentRecord> findByOrderByPublishedAtDesc(Pageable pageable) {
        List<AggregatedContentRecord> records = dsl.selectFrom(AGGREGATED_CONTENT)
                .orderBy(AGGREGATED_CONTENT.PUBLISHED_AT.desc())
                .limit(pageable.getPageSize())
                .offset(pageable.getOffset())
                .fetch();

        long total = dsl.fetchCount(AGGREGATED_CONTENT);

        return new PageImpl<>(records, pageable, total);
    }

    /**
     * Count content created after timestamp.
     */
    public long countByCreatedAtAfter(Instant timestamp) {
        return dsl.fetchCount(
            dsl.selectFrom(AGGREGATED_CONTENT)
               .where(AGGREGATED_CONTENT.CREATED_AT.greaterThan(timestamp))
        );
    }

    /**
     * Find by content hash.
     */
    public Optional<AggregatedContentRecord> findByContentHash(String contentHash) {
        return dsl.selectFrom(AGGREGATED_CONTENT)
                .where(AGGREGATED_CONTENT.CONTENT_HASH.eq(contentHash))
                .fetchOptional();
    }

    /**
     * Save content (insert or update)
     */
    public AggregatedContentRecord save(AggregatedContentRecord record) {
        if (record.getId() == null) {
            record.setCreatedAt(Instant.now());
            record.setUpdatedAt(Instant.now());
            dsl.attach(record);
            record.store();
            return record.refresh();
        } else {
            record.setUpdatedAt(Instant.now());
            dsl.attach(record);
            record.update();
            return record.refresh();
        }
    }

    /**
     * Batch insert content
     */
    public void insertBatch(List<AggregatedContentRecord> records) {
        Instant now = Instant.now();
        records.forEach(r -> {
            if (r.getCreatedAt() == null) {
                r.setCreatedAt(now);
            }
            r.setUpdatedAt(now);
        });

        dsl.transaction(config -> {
            for (AggregatedContentRecord record : records) {
                dsl.attach(record);
                record.store();
            }
        });
    }
}
