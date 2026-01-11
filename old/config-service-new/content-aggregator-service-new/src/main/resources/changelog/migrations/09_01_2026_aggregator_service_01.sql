CREATE TABLE IF NOT EXISTS unified_content (
    id UUID DEFAULT gen_random_uuid(),
    content_hash VARCHAR(64) NOT NULL,
    source_type VARCHAR(50) NOT NULL,
    source_id VARCHAR(255) NOT NULL,
    published_at TIMESTAMP NOT NULL,
    title TEXT,
    content TEXT,
    media JSONB,
    metadata JSONB,
    created_at TIMESTAMP DEFAULT NOW() NOT NULL,
    PRIMARY KEY (id, published_at)
) PARTITION BY RANGE (published_at);

CREATE TABLE IF NOT EXISTS unified_content_2025_01 PARTITION OF unified_content
    FOR VALUES FROM ('2025-01-01') TO ('2025-02-01');

CREATE INDEX IF NOT EXISTS idx_unified_content_hash ON unified_content(content_hash);
CREATE UNIQUE INDEX IF NOT EXISTS idx_unified_content_unique 
    ON unified_content(content_hash, published_at);
