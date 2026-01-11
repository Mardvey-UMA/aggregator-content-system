package com.contentagg.config.repository;

import com.contentagg.config.db.tables.Sources;
import com.contentagg.config.db.tables.records.SourcesRecord;
import com.contentagg.config.enums.SourceType;
import org.jooq.DSLContext;
import org.jooq.Result;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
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
    public List<SourcesRecord> findAll() {
        return dsl.selectFrom(SOURCES)
                .fetch();
    }

    /**
     * Find all active sources (isActive = true)
     */
    public List<SourcesRecord> findActive() {
        return dsl.selectFrom(SOURCES)
                .where(SOURCES.IS_ACTIVE.isTrue())
                .fetch();
    }

    /**
     * Find all sources of a specific type
     */
    public List<SourcesRecord> findByType(SourceType type) {
        return dsl.selectFrom(SOURCES)
                .where(SOURCES.SOURCE_TYPE.eq(type.name()))
                .fetch();
    }

    /**
     * Find active sources of a specific type
     */
    public List<SourcesRecord> findActiveByType(SourceType type) {
        return dsl.selectFrom(SOURCES)
                .where(SOURCES.SOURCE_TYPE.eq(type.name()))
                .and(SOURCES.IS_ACTIVE.isTrue())
                .fetch();
    }

    /**
     * Find source by ID
     */
    public Optional<SourcesRecord> findById(UUID id) {
        return dsl.selectFrom(SOURCES)
                .where(SOURCES.ID.eq(id))
                .fetchOptional();
    }

    /**
     * Find source by type and name
     */
    public Optional<SourcesRecord> findByTypeAndName(SourceType type, String name) {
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
    public List<SourcesRecord> findSourcesNeedingUpdate() {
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
    public SourcesRecord insert(SourcesRecord record) {
        record.setCreatedAt(LocalDateTime.now());
        record.setUpdatedAt(LocalDateTime.now());
        dsl.attach(record);
        record.store();
        record.refresh();
        return record;
    }

    /**
     * Update existing source
     */
    public SourcesRecord update(SourcesRecord record) {
        record.setUpdatedAt(LocalDateTime.now());
        dsl.attach(record);
        record.update();
        record.refresh();
        return record;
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
     * Batch insert sources using true jOOQ batch.
     *
     * Использует настоящий batch insert для максимальной производительности.
     * Вместо N отдельных INSERT запросов выполняет один многозначный INSERT.
     */
    public void insertBatch(List<SourcesRecord> records) {
        LocalDateTime now = LocalDateTime.now();
        records.forEach(r -> {
            r.setCreatedAt(now);
            r.setUpdatedAt(now);
        });

        // Настоящий batch insert для максимальной производительности
        dsl.transaction(config -> {
            dsl.batchInsert(records).execute();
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
