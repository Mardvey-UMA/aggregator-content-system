package com.contentagg.config.repository;

import com.contentagg.config.db.tables.Sources;
import com.contentagg.config.db.tables.records.SourceRecord;
import com.contentagg.config.enums.SourceType;
import org.jooq.DSLContext;
import org.jooq.Result;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.contentagg.config.db.tables.Sources.SOURCES;

/**
 * jOOQ repository for Source entity.
 * Provides type-safe database operations for source configurations.
 */
@Repository
public class SourceRepository {

    private final DSLContext dsl;

    public SourceRepository(DSLContext dsl) {
        this.dsl = dsl;
    }

    /**
     * Find all sources
     */
    public List<SourceRecord> findAll() {
        return dsl.selectFrom(SOURCES)
                .fetch();
    }

    /**
     * Find all active sources (isActive = true)
     */
    public List<SourceRecord> findActive() {
        return dsl.selectFrom(SOURCES)
                .where(SOURCES.IS_ACTIVE.isTrue())
                .fetch();
    }

    /**
     * Find all sources of a specific type
     */
    public List<SourceRecord> findByType(SourceType type) {
        return dsl.selectFrom(SOURCES)
                .where(SOURCES.SOURCE_TYPE.eq(type.name()))
                .fetch();
    }

    /**
     * Find active sources of a specific type
     */
    public List<SourceRecord> findActiveByType(SourceType type) {
        return dsl.selectFrom(SOURCES)
                .where(SOURCES.SOURCE_TYPE.eq(type.name()))
                .and(SOURCES.IS_ACTIVE.isTrue())
                .fetch();
    }

    /**
     * Find source by ID
     */
    public Optional<SourceRecord> findById(UUID id) {
        return dsl.selectFrom(SOURCES)
                .where(SOURCES.ID.eq(id))
                .fetchOptional();
    }

    /**
     * Find source by type and name
     */
    public Optional<SourceRecord> findByTypeAndName(SourceType type, String name) {
        return dsl.selectFrom(SOURCES)
                .where(SOURCES.SOURCE_TYPE.eq(type.name()))
                .and(SOURCES.NAME.eq(name))
                .fetchOptional();
    }

    /**
     * Check if source exists by type and name
     */
    public boolean existsByTypeAndName(SourceType type, String name) {
        return dsl.fetchExists(
            dsl.selectFrom(SOURCES)
               .where(SOURCES.SOURCE_TYPE.eq(type.name()))
               .and(SOURCES.NAME.eq(name))
        );
    }

    /**
     * Find sources that need to be updated based on their update frequency
     */
    public List<SourceRecord> findSourcesNeedingUpdate() {
        return dsl.selectFrom(SOURCES)
                .where(SOURCES.IS_ACTIVE.isTrue())
                .and(SOURCES.UPDATED_AT.lessThan(
                    SOURCES.UPDATED_AT.minus(SOURCES.UPDATE_FREQUENCY_MINUTES.multiply(60L))
                ))
                .orderBy(SOURCES.UPDATED_AT.asc())
                .fetch();
    }

    /**
     * Insert new source
     */
    public SourceRecord insert(SourceRecord record) {
        record.setCreatedAt(Instant.now());
        record.setUpdatedAt(Instant.now());
        dsl.attach(record);
        record.store();
        return record.refresh();
    }

    /**
     * Update existing source
     */
    public SourceRecord update(SourceRecord record) {
        record.setUpdatedAt(Instant.now());
        dsl.attach(record);
        record.update();
        return record.refresh();
    }

    /**
     * Delete source by ID
     */
    public int deleteById(UUID id) {
        return dsl.deleteFrom(SOURCES)
                .where(SOURCES.ID.eq(id))
                .execute();
    }

    /**
     * Batch insert sources
     */
    public void insertBatch(List<SourceRecord> records) {
        Instant now = Instant.now();
        records.forEach(r -> {
            r.setCreatedAt(now);
            r.setUpdatedAt(now);
        });

        dsl.transaction(config -> {
            for (SourceRecord record : records) {
                dsl.attach(record);
                record.store();
            }
        });
    }

    /**
     * Count all sources
     */
    public long count() {
        return dsl.fetchCount(SOURCES);
    }

    /**
     * Count active sources
     */
    public long countActive() {
        return dsl.fetchCount(
            dsl.selectFrom(SOURCES)
               .where(SOURCES.IS_ACTIVE.isTrue())
        );
    }
}
