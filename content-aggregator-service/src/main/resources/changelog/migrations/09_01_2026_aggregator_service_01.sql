-- Liquibase migration for content-aggregator-service
-- Author: Claude
-- Date: 2026-01-09

-- ============================================================================
-- TABLE: aggregated_content
-- ============================================================================
-- Change Set: create_aggregated_content_table
-- Description: Stores aggregated content from all parsers with deduplication

CREATE TABLE IF NOT EXISTS aggregated_content (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    content_hash VARCHAR(64) NOT NULL,
    title VARCHAR(500),
    description TEXT,
    source_id VARCHAR(255) NOT NULL,
    source_type VARCHAR(50) NOT NULL,
    url VARCHAR(2048),
    published_at TIMESTAMP NOT NULL,
    author VARCHAR(255),
    media JSONB,
    metadata JSONB,
    created_at TIMESTAMP DEFAULT NOW() NOT NULL,
    updated_at TIMESTAMP DEFAULT NOW() NOT NULL
);

-- Indexes for aggregated_content
CREATE INDEX IF NOT EXISTS idx_aggregated_content_hash ON aggregated_content(content_hash);
CREATE INDEX IF NOT EXISTS idx_aggregated_content_source_id ON aggregated_content(source_id);
CREATE INDEX IF NOT EXISTS idx_aggregated_content_source_type ON aggregated_content(source_type);
CREATE INDEX IF NOT EXISTS idx_aggregated_content_published_at ON aggregated_content(published_at DESC);
CREATE INDEX IF NOT EXISTS idx_aggregated_content_created_at ON aggregated_content(created_at DESC);

-- Composite index for source + published_at queries
CREATE INDEX IF NOT EXISTS idx_aggregated_content_source_published ON aggregated_content(source_type, published_at DESC);

-- Unique constraint for content deduplication
CREATE UNIQUE INDEX IF NOT EXISTS uk_aggregated_content_hash ON aggregated_content(content_hash);

-- Comments for documentation
COMMENT ON TABLE aggregated_content IS 'Stores aggregated content from all parsers with deduplication by content hash';
COMMENT ON COLUMN aggregated_content.content_hash IS 'SHA-256 hash of content for deduplication';
COMMENT ON COLUMN aggregated_content.source_id IS 'ID of the source (e.g., channel username, hub alias)';
COMMENT ON COLUMN aggregated_content.source_type IS 'Type of source (TELEGRAM_CHANNEL, HABR_COMPANY, etc.)';
COMMENT ON COLUMN aggregated_content.media IS 'JSONB field with media attachments (images, videos)';
COMMENT ON COLUMN aggregated_content.metadata IS 'JSONB field with additional metadata';

-- ============================================================================
-- TABLE: parser_metrics
-- ============================================================================
-- Change Set: create_parser_metrics_table
-- Description: Stores parser performance metrics

CREATE TABLE IF NOT EXISTS parser_metrics (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    source_id VARCHAR(255) NOT NULL,
    source_type VARCHAR(50) NOT NULL,
    posts_count INTEGER NOT NULL DEFAULT 0,
    errors_count INTEGER NOT NULL DEFAULT 0,
    avg_processing_time_ms INTEGER,
    last_processed_at TIMESTAMP,
    date DATE NOT NULL,
    created_at TIMESTAMP DEFAULT NOW() NOT NULL
);

-- Indexes for parser_metrics
CREATE INDEX IF NOT EXISTS idx_parser_metrics_source_id ON parser_metrics(source_id);
CREATE INDEX IF NOT EXISTS idx_parser_metrics_source_type ON parser_metrics(source_type);
CREATE INDEX IF NOT EXISTS idx_parser_metrics_date ON parser_metrics(date DESC);
CREATE INDEX IF NOT EXISTS idx_parser_metrics_source_date ON parser_metrics(source_id, date DESC);

-- Unique constraint for one record per source per day
CREATE UNIQUE INDEX IF NOT EXISTS uk_parser_metrics_source_date ON parser_metrics(source_id, date);

-- Comments for documentation
COMMENT ON TABLE parser_metrics IS 'Stores daily parser performance metrics per source';
COMMENT ON COLUMN parser_metrics.posts_count IS 'Number of posts processed on this date';
COMMENT ON COLUMN parser_metrics.errors_count IS 'Number of errors encountered on this date';
COMMENT ON COLUMN parser_metrics.avg_processing_time_ms IS 'Average processing time in milliseconds';
COMMENT ON COLUMN parser_metrics.last_processed_at IS 'Timestamp of last processed content';

-- ============================================================================
-- TRIGGERS: Updated timestamp
-- ============================================================================

-- Function to update updated_at timestamp
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- Trigger for aggregated_content
DROP TRIGGER IF EXISTS update_aggregated_content_updated_at ON aggregated_content;
CREATE TRIGGER update_aggregated_content_updated_at
    BEFORE UPDATE ON aggregated_content
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();
