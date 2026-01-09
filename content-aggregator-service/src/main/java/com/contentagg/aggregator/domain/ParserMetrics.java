package com.contentagg.aggregator.domain;

import com.contentagg.aggregator.enums.SourceType;
import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Entity representing parser metrics for monitoring and analytics.
 * Stores daily metrics per source.
 */
@Entity
@Table(name = "parser_metrics", indexes = {
    @Index(name = "idx_parser_metrics_source_id", columnList = "source_id"),
    @Index(name = "idx_parser_metrics_source_type", columnList = "source_type"),
    @Index(name = "idx_parser_metrics_date", columnList = "date"),
    @Index(name = "idx_parser_metrics_source_date", columnList = "source_id, date")
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_parser_metrics_source_date", columnNames = {"source_id", "date"})
})
public class ParserMetrics {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "source_id", nullable = false)
    private String sourceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, length = 50)
    private SourceType sourceType;

    @Column(name = "posts_count", nullable = false)
    private Integer postsCount = 0;

    @Column(name = "errors_count", nullable = false)
    private Integer errorsCount = 0;

    @Column(name = "avg_processing_time_ms")
    private Integer avgProcessingTimeMs;

    @Column(name = "last_processed_at")
    private Instant lastProcessedAt;

    @Column(name = "date", nullable = false)
    private LocalDate date;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        if (date == null) {
            date = LocalDate.now();
        }
    }

    // Getters and Setters

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getSourceId() {
        return sourceId;
    }

    public void setSourceId(String sourceId) {
        this.sourceId = sourceId;
    }

    public SourceType getSourceType() {
        return sourceType;
    }

    public void setSourceType(SourceType sourceType) {
        this.sourceType = sourceType;
    }

    public Integer getPostsCount() {
        return postsCount;
    }

    public void setPostsCount(Integer postsCount) {
        this.postsCount = postsCount;
    }

    public Integer getErrorsCount() {
        return errorsCount;
    }

    public void setErrorsCount(Integer errorsCount) {
        this.errorsCount = errorsCount;
    }

    public Integer getAvgProcessingTimeMs() {
        return avgProcessingTimeMs;
    }

    public void setAvgProcessingTimeMs(Integer avgProcessingTimeMs) {
        this.avgProcessingTimeMs = avgProcessingTimeMs;
    }

    public Instant getLastProcessedAt() {
        return lastProcessedAt;
    }

    public void setLastProcessedAt(Instant lastProcessedAt) {
        this.lastProcessedAt = lastProcessedAt;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return "ParserMetrics{" +
                "id=" + id +
                ", sourceId='" + sourceId + '\'' +
                ", sourceType=" + sourceType +
                ", postsCount=" + postsCount +
                ", errorsCount=" + errorsCount +
                ", avgProcessingTimeMs=" + avgProcessingTimeMs +
                ", date=" + date +
                '}';
    }
}
