package com.contentagg.parser.repository;

import com.contentagg.parser.domain.ParserTask;
import com.contentagg.parser.enums.SourceType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Repository for ParserTask entity.
 */
@Repository
public interface ParserTaskRepository extends JpaRepository<ParserTask, UUID> {

    /**
     * Find pending tasks scheduled before now.
     */
    List<ParserTask> findByStatusAndScheduledAtBeforeOrderByScheduledAt(
            String status,
            Instant scheduledAt
    );

    /**
     * Find tasks by source ID.
     */
    List<ParserTask> findBySourceIdOrderByScheduledAtDesc(UUID sourceId);

    /**
     * Find tasks by source type.
     */
    List<ParserTask> findBySourceTypeOrderByScheduledAtDesc(SourceType sourceType);

    /**
     * Count pending tasks by source.
     */
    long countBySourceIdAndStatus(UUID sourceId, String status);
}
