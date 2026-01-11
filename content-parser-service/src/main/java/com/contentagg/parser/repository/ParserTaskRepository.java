package com.contentagg.parser.repository;

import com.contentagg.parser.db.tables.ParserTasks;
import com.contentagg.parser.db.tables.records.ParserTasksRecord;
import com.contentagg.parser.enums.SourceType;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static com.contentagg.parser.db.tables.ParserTasks.PARSER_TASKS;

/**
 * jOOQ repository for ParserTask entity.
 */
@Repository
public class ParserTaskRepository {

    private final DSLContext dsl;

    public ParserTaskRepository(DSLContext dsl) {
        this.dsl = dsl;
    }

    /**
     * Find pending tasks scheduled before now.
     */
    public List<ParserTasksRecord> findPendingScheduledBefore(Instant scheduledAt) {
        LocalDateTime scheduledDateTime = scheduledAt != null
            ? LocalDateTime.ofInstant(scheduledAt, ZoneId.systemDefault())
            : null;
        return dsl.selectFrom(PARSER_TASKS)
                .where(PARSER_TASKS.STATUS.eq("PENDING"))
                .and(PARSER_TASKS.SCHEDULED_AT.lessOrEqual(scheduledDateTime))
                .orderBy(PARSER_TASKS.SCHEDULED_AT.asc())
                .fetch();
    }

    /**
     * Find tasks by source ID.
     */
    public List<ParserTasksRecord> findBySourceId(UUID sourceId) {
        return dsl.selectFrom(PARSER_TASKS)
                .where(PARSER_TASKS.SOURCE_ID.eq(sourceId))
                .orderBy(PARSER_TASKS.SCHEDULED_AT.desc())
                .fetch();
    }

    /**
     * Find tasks by source type.
     */
    public List<ParserTasksRecord> findBySourceType(SourceType sourceType) {
        return dsl.selectFrom(PARSER_TASKS)
                .where(PARSER_TASKS.SOURCE_TYPE.eq(sourceType.name()))
                .orderBy(PARSER_TASKS.SCHEDULED_AT.desc())
                .fetch();
    }

    /**
     * Count pending tasks by source.
     */
    public long countBySourceIdAndStatus(UUID sourceId, String status) {
        return dsl.fetchCount(
            dsl.selectFrom(PARSER_TASKS)
               .where(PARSER_TASKS.SOURCE_ID.eq(sourceId))
               .and(PARSER_TASKS.STATUS.eq(status))
        );
    }

    /**
     * Save (insert or update) task
     */
    public ParserTasksRecord save(ParserTasksRecord record) {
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
     * Find task by ID
     */
    public ParserTasksRecord findById(UUID id) {
        return dsl.selectFrom(PARSER_TASKS)
                .where(PARSER_TASKS.ID.eq(id))
                .fetchOne();
    }

    /**
     * Count all tasks
     */
    public long count() {
        return dsl.fetchCount(PARSER_TASKS);
    }

    /**
     * Batch insert tasks using true jOOQ batch.
     *
     * Использует настоящий batch insert для максимальной производительности.
     * Вместо N отдельных INSERT запросов выполняет один многозначный INSERT.
     */
    public void insertBatch(List<ParserTasksRecord> records) {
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
}
