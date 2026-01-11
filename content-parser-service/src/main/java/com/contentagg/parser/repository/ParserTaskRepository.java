package com.contentagg.parser.repository;

import com.contentagg.parser.db.tables.ParserTasks;
import com.contentagg.parser.db.tables.records.ParserTaskRecord;
import com.contentagg.parser.enums.SourceType;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import java.time.Instant;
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
    public List<ParserTaskRecord> findPendingScheduledBefore(Instant scheduledAt) {
        return dsl.selectFrom(PARSER_TASKS)
                .where(PARSER_TASKS.STATUS.eq("PENDING"))
                .and(PARSER_TASKS.SCHEDULED_AT.lessOrEqual(scheduledAt))
                .orderBy(PARSER_TASKS.SCHEDULED_AT.asc())
                .fetch();
    }

    /**
     * Find tasks by source ID.
     */
    public List<ParserTaskRecord> findBySourceId(UUID sourceId) {
        return dsl.selectFrom(PARSER_TASKS)
                .where(PARSER_TASKS.SOURCE_ID.eq(sourceId))
                .orderBy(PARSER_TASKS.SCHEDULED_AT.desc())
                .fetch();
    }

    /**
     * Find tasks by source type.
     */
    public List<ParserTaskRecord> findBySourceType(SourceType sourceType) {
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
    public ParserTaskRecord save(ParserTaskRecord record) {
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
     * Find task by ID
     */
    public ParserTaskRecord findById(UUID id) {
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
     * Batch insert tasks
     */
    public void insertBatch(List<ParserTaskRecord> records) {
        Instant now = Instant.now();
        records.forEach(r -> {
            if (r.getCreatedAt() == null) {
                r.setCreatedAt(now);
            }
            r.setUpdatedAt(now);
        });

        dsl.transaction(config -> {
            for (ParserTaskRecord record : records) {
                dsl.attach(record);
                record.store();
            }
        });
    }
}
