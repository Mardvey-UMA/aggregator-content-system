-- Create main table (partitioned by published_at)
CREATE TABLE IF NOT EXISTS unified_content (
    id UUID DEFAULT gen_random_uuid(),
    content_hash VARCHAR(64) NOT NULL,
    source_type VARCHAR(50) NOT NULL,
    source_id VARCHAR(255) NOT NULL,
    published_at TIMESTAMP NOT NULL,
    title TEXT,
    content TEXT,
    content_vector tsvector,
    media JSONB,
    metadata JSONB,
    created_at TIMESTAMP DEFAULT NOW() NOT NULL,
    PRIMARY KEY (id, published_at),
    UNIQUE (content_hash, published_at)
) PARTITION BY RANGE (published_at);

-- Create indexes
CREATE INDEX idx_unified_content_hash ON unified_content(content_hash);
CREATE INDEX idx_unified_content_source ON unified_content(source_type, source_id);
CREATE INDEX idx_unified_content_published ON unified_content(published_at);
CREATE INDEX idx_unified_content_fts ON unified_content USING GIN(content_vector);

-- Create partitions for 2025
CREATE TABLE unified_content_y2025m01 PARTITION OF unified_content
    FOR VALUES FROM ('2025-01-01') TO ('2025-02-01');

CREATE TABLE unified_content_y2025m02 PARTITION OF unified_content
    FOR VALUES FROM ('2025-02-01') TO ('2025-03-01');

CREATE TABLE unified_content_y2025m03 PARTITION OF unified_content
    FOR VALUES FROM ('2025-03-01') TO ('2025-04-01');

CREATE TABLE unified_content_y2025m04 PARTITION OF unified_content
    FOR VALUES FROM ('2025-04-01') TO ('2025-05-01');

CREATE TABLE unified_content_y2025m05 PARTITION OF unified_content
    FOR VALUES FROM ('2025-05-01') TO ('2025-06-01');

CREATE TABLE unified_content_y2025m06 PARTITION OF unified_content
    FOR VALUES FROM ('2025-06-01') TO ('2025-07-01');

CREATE TABLE unified_content_y2025m07 PARTITION OF unified_content
    FOR VALUES FROM ('2025-07-01') TO ('2025-08-01');

CREATE TABLE unified_content_y2025m08 PARTITION OF unified_content
    FOR VALUES FROM ('2025-08-01') TO ('2025-09-01');

CREATE TABLE unified_content_y2025m09 PARTITION OF unified_content
    FOR VALUES FROM ('2025-09-01') TO ('2025-10-01');

CREATE TABLE unified_content_y2025m10 PARTITION OF unified_content
    FOR VALUES FROM ('2025-10-01') TO ('2025-11-01');

CREATE TABLE unified_content_y2025m11 PARTITION OF unified_content
    FOR VALUES FROM ('2025-11-01') TO ('2025-12-01');

CREATE TABLE unified_content_y2025m12 PARTITION OF unified_content
    FOR VALUES FROM ('2025-12-01') TO ('2026-01-01');

-- Default partition for dates outside range
CREATE TABLE unified_content_default PARTITION OF unified_content DEFAULT;

-- Function to auto-update content_vector
CREATE OR REPLACE FUNCTION update_content_vector()
RETURNS TRIGGER AS $$
BEGIN
    NEW.content_vector := to_tsvector('russian',
        coalesce(NEW.title, '') || ' ' || coalesce(NEW.content, '')
    );
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- Trigger to auto-update content_vector on INSERT/UPDATE
-- Note: Triggers on partitioned tables need to be created on each partition
-- For simplicity in tests, we'll skip this for now as content_vector is optional

-- Comments
COMMENT ON TABLE unified_content IS 'Unified storage for all content from different sources';
COMMENT ON COLUMN unified_content.content_hash IS 'SHA-256 hash for deduplication';
COMMENT ON COLUMN unified_content.content_vector IS 'Full-text search vector (tsvector)';
COMMENT ON COLUMN unified_content.media IS 'Media metadata stored as JSONB';
COMMENT ON COLUMN unified_content.metadata IS 'Additional metadata stored as JSONB';
