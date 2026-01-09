-- Create tables for aggregator service
-- liquibase formatted sql

CREATE TABLE IF NOT EXISTS unified_content (
    id UUID DEFAULT gen_random_uuid(),
    content_hash VARCHAR(64) NOT NULL,
    source_type VARCHAR(50) NOT NULL,
    source_id VARCHAR(255) NOT NULL,
    published_at TIMESTAMP NOT NULL,
    title TEXT,
    content TEXT,
    content_vector TSVECTOR,
    media JSONB,
    author JSONB,
    stats JSONB,
    metadata JSONB,
    url VARCHAR(2048),
    language VARCHAR(10),
    status VARCHAR(50) DEFAULT 'ACTIVE',
    tags TEXT[],
    created_at TIMESTAMP DEFAULT NOW() NOT NULL,
    updated_at TIMESTAMP DEFAULT NOW() NOT NULL,
    PRIMARY KEY (id, published_at)
) PARTITION BY RANGE (published_at);

-- Create partitions by month for 2025
CREATE TABLE IF NOT EXISTS unified_content_2025_01 PARTITION OF unified_content
    FOR VALUES FROM ('2025-01-01') TO ('2025-02-01');

CREATE TABLE IF NOT EXISTS unified_content_2025_02 PARTITION OF unified_content
    FOR VALUES FROM ('2025-02-01') TO ('2025-03-01');

CREATE TABLE IF NOT EXISTS unified_content_2025_03 PARTITION OF unified_content
    FOR VALUES FROM ('2025-03-01') TO ('2025-04-01');

CREATE TABLE IF NOT EXISTS unified_content_2025_04 PARTITION OF unified_content
    FOR VALUES FROM ('2025-04-01') TO ('2025-05-01');

CREATE TABLE IF NOT EXISTS unified_content_2025_05 PARTITION OF unified_content
    FOR VALUES FROM ('2025-05-01') TO ('2025-06-01');

CREATE TABLE IF NOT EXISTS unified_content_2025_06 PARTITION OF unified_content
    FOR VALUES FROM ('2025-06-01') TO ('2025-07-01');

CREATE TABLE IF NOT EXISTS unified_content_2025_07 PARTITION OF unified_content
    FOR VALUES FROM ('2025-07-01') TO ('2025-08-01');

CREATE TABLE IF NOT EXISTS unified_content_2025_08 PARTITION OF unified_content
    FOR VALUES FROM ('2025-08-01') TO ('2025-09-01');

CREATE TABLE IF NOT EXISTS unified_content_2025_09 PARTITION OF unified_content
    FOR VALUES FROM ('2025-09-01') TO ('2025-10-01');

CREATE TABLE IF NOT EXISTS unified_content_2025_10 PARTITION OF unified_content
    FOR VALUES FROM ('2025-10-01') TO ('2025-11-01');

CREATE TABLE IF NOT EXISTS unified_content_2025_11 PARTITION OF unified_content
    FOR VALUES FROM ('2025-11-01') TO ('2025-12-01');

CREATE TABLE IF NOT EXISTS unified_content_2025_12 PARTITION OF unified_content
    FOR VALUES FROM ('2025-12-01') TO ('2026-01-01');

-- Default partition for dates outside the defined range
CREATE TABLE IF NOT EXISTS unified_content_default PARTITION OF unified_content
    DEFAULT;

-- Create indexes for performance
CREATE INDEX IF NOT EXISTS idx_unified_content_hash
    ON unified_content(content_hash);

CREATE INDEX IF NOT EXISTS idx_unified_content_source
    ON unified_content(source_type, source_id);

CREATE INDEX IF NOT EXISTS idx_unified_content_published
    ON unified_content(published_at DESC);

CREATE INDEX IF NOT EXISTS idx_unified_content_status
    ON unified_content(status);

-- Full-text search index
CREATE INDEX IF NOT EXISTS idx_unified_content_fts
    ON unified_content USING GIN(content_vector);

-- Unique constraint for deduplication
CREATE UNIQUE INDEX IF NOT EXISTS idx_unified_content_unique_hash
    ON unified_content(content_hash, published_at);

-- Create trigger for updated_at
CREATE OR REPLACE FUNCTION update_unified_content_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ language 'plpgsql';

CREATE TRIGGER update_unified_content_updated_at
    BEFORE UPDATE ON unified_content
    FOR EACH ROW
    EXECUTE FUNCTION update_unified_content_updated_at();

COMMENT ON TABLE unified_content IS 'Aggregated content from all sources';
COMMENT ON COLUMN unified_content.content_hash IS 'SHA-256 hash for deduplication';
COMMENT ON COLUMN unified_content.content_vector IS 'Full-text search vector';
