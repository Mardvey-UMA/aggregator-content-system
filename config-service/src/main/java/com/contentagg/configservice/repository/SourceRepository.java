package com.contentagg.configservice.repository;
import com.contentagg.common.domain.SourceType;

import com.contentagg.configservice.domain.Source;
import com.contentagg.common.domain.SourceType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface SourceRepository extends JpaRepository<Source, UUID> {

    @Query("SELECT s FROM Source s WHERE s.deletedAt IS NULL")
    List<Source> findAllActive();

    @Query("SELECT s FROM Source s WHERE s.deletedAt IS NULL AND s.enabled = true")
    List<Source> findAllEnabled();

    @Query("SELECT s FROM Source s WHERE s.sourceType = :type AND s.deletedAt IS NULL")
    List<Source> findBySourceType(SourceType type);

    @Query("SELECT s FROM Source s WHERE s.sourceType = :type AND s.enabled = true AND s.deletedAt IS NULL")
    List<Source> findBySourceTypeAndEnabled(SourceType type);
}
