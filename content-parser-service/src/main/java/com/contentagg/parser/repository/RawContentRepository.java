package com.contentagg.parser.repository;

import com.contentagg.parser.enums.SourceType;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.contentagg.parser.db.tables.RawContent.RAW_CONTENT;

/**
 * jOOQ repository for RawContent entity.
 *
 * Таблица raw_content используется для двухфазового парсинга:
 * 1. Фаза получения сырых данных от источника
 * 2. Фаза обработки и агрегации
 */
@Repository
public class RawContentRepository {

    private final DSLContext dsl;

    public RawContentRepository(DSLContext dsl) {
        this.dsl = dsl;
    }

    /**
     * Find pending content scheduled before now.
     */
    public List<com.contentagg.parser.db.tables.records.RawContentRecord> findPendingScheduledBefore(Instant receivedAt) {
        LocalDateTime receivedDateTime = receivedAt != null
            ? LocalDateTime.ofInstant(receivedAt, ZoneId.systemDefault())
            : null;
        return dsl.selectFrom(RAW_CONTENT)
                .where(RAW_CONTENT.PROCESSING_STATUS.eq("PENDING"))
                .and(RAW_CONTENT.RECEIVED_AT.lessOrEqual(receivedDateTime))
                .orderBy(RAW_CONTENT.RECEIVED_AT.asc())
                .fetch();
    }

    /**
     * Find FAILED content with retry count less than specified limit.
     */
    public List<com.contentagg.parser.db.tables.records.RawContentRecord> findFailedWithRetryLimit(int maxRetries) {
        return dsl.selectFrom(RAW_CONTENT)
                .where(RAW_CONTENT.PROCESSING_STATUS.eq("FAILED"))
                .and(RAW_CONTENT.RETRY_COUNT.lessThan(maxRetries))
                .orderBy(RAW_CONTENT.RECEIVED_AT.asc())
                .fetch();
    }

    /**
     * Find by content hash (for deduplication).
     */
    public Optional<com.contentagg.parser.db.tables.records.RawContentRecord> findByContentHash(String contentHash) {
        return dsl.selectFrom(RAW_CONTENT)
                .where(RAW_CONTENT.CONTENT_HASH.eq(contentHash))
                .fetchOptional();
    }

    /**
     * Find by source ID and processing status.
     */
    public List<com.contentagg.parser.db.tables.records.RawContentRecord> findBySourceIdAndStatus(
            UUID sourceId, String status) {
        return dsl.selectFrom(RAW_CONTENT)
                .where(RAW_CONTENT.SOURCE_ID.eq(sourceId))
                .and(RAW_CONTENT.PROCESSING_STATUS.eq(status))
                .orderBy(RAW_CONTENT.RECEIVED_AT.desc())
                .fetch();
    }

    /**
     * Find by source type and processing status.
     */
    public List<com.contentagg.parser.db.tables.records.RawContentRecord> findBySourceTypeAndStatus(
            SourceType sourceType, String status) {
        return dsl.selectFrom(RAW_CONTENT)
                .where(RAW_CONTENT.SOURCE_TYPE.eq(sourceType.name()))
                .and(RAW_CONTENT.PROCESSING_STATUS.eq(status))
                .orderBy(RAW_CONTENT.RECEIVED_AT.desc())
                .fetch();
    }

    /**
     * Update processing status for a record.
     */
    public int updateProcessingStatus(UUID id, String newStatus, String errorMessage) {
        var update = dsl.update(RAW_CONTENT)
                .set(RAW_CONTENT.PROCESSING_STATUS, newStatus)
                .set(RAW_CONTENT.UPDATED_AT, LocalDateTime.now());

        if ("COMPLETED".equals(newStatus)) {
            update.set(RAW_CONTENT.PROCESSED_AT, LocalDateTime.now());
        } else if ("FAILED".equals(newStatus) && errorMessage != null) {
            update.set(RAW_CONTENT.ERROR_MESSAGE, errorMessage)
                  .set(RAW_CONTENT.RETRY_COUNT, RAW_CONTENT.RETRY_COUNT.plus(1));
        }

        return update.where(RAW_CONTENT.ID.eq(id))
               .execute();
    }

    /**
     * Save (insert or update) raw content.
     */
    public com.contentagg.parser.db.tables.records.RawContentRecord save(
            com.contentagg.parser.db.tables.records.RawContentRecord record) {
        if (record.getId() == null) {
            record.setCreatedAt(LocalDateTime.now());
            record.setUpdatedAt(LocalDateTime.now());
            dsl.attach(record);
            record.store();
            record.refresh();
            return record;
        } else {
            record.setUpdatedAt(LocalDateTime.now());
            dsl.attach(record);
            record.update();
            record.refresh();
            return record;
        }
    }

    /**
     * Batch insert raw content with true jOOQ batch.
     *
     * Использует настоящий batch insert вместо цикла для максимальной производительности.
     */
    public void insertBatch(List<com.contentagg.parser.db.tables.records.RawContentRecord> records) {
        LocalDateTime now = LocalDateTime.now();
        records.forEach(r -> {
            if (r.getCreatedAt() == null) {
                r.setCreatedAt(now);
            }
            r.setUpdatedAt(now);
        });

        // Настоящий batch insert для максимальной производительности
        dsl.transaction(config -> {
            dsl.batchInsert(records).execute();
        });
    }

    /**
     * Count by processing status.
     */
    public long countByStatus(String status) {
        return dsl.fetchCount(
            dsl.selectFrom(RAW_CONTENT)
               .where(RAW_CONTENT.PROCESSING_STATUS.eq(status))
        );
    }

    /**
     * Count by source ID and status.
     */
    public long countBySourceIdAndStatus(UUID sourceId, String status) {
        return dsl.fetchCount(
            dsl.selectFrom(RAW_CONTENT)
               .where(RAW_CONTENT.SOURCE_ID.eq(sourceId))
               .and(RAW_CONTENT.PROCESSING_STATUS.eq(status))
        );
    }

    /**
     * Delete old completed records (cleanup).
     */
    public int deleteOldCompleted(Instant olderThan) {
        LocalDateTime olderThanDateTime = olderThan != null
            ? LocalDateTime.ofInstant(olderThan, ZoneId.systemDefault())
            : null;
        return dsl.deleteFrom(RAW_CONTENT)
                .where(RAW_CONTENT.PROCESSING_STATUS.eq("COMPLETED"))
                .and(RAW_CONTENT.PROCESSED_AT.lessThan(olderThanDateTime))
                .execute();
    }

    /**
     * Find by ID.
     */
    public Optional<com.contentagg.parser.db.tables.records.RawContentRecord> findById(UUID id) {
        return dsl.selectFrom(RAW_CONTENT)
                .where(RAW_CONTENT.ID.eq(id))
                .fetchOptional();
    }
}
