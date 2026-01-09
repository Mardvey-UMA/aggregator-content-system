CREATE TABLE IF NOT EXISTS sources (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    source_type VARCHAR(50) NOT NULL,
    source_name VARCHAR(255) NOT NULL,
    enabled BOOLEAN DEFAULT true NOT NULL,
    config JSONB NOT NULL,
    created_at TIMESTAMP DEFAULT NOW() NOT NULL,
    updated_at TIMESTAMP DEFAULT NOW() NOT NULL,
    deleted_at TIMESTAMP NULL
);

CREATE INDEX idx_sources_enabled ON sources(enabled) WHERE deleted_at IS NULL;
CREATE INDEX idx_sources_type ON sources(source_type) WHERE deleted_at IS NULL;
CREATE INDEX idx_sources_type_enabled ON sources(source_type, enabled) WHERE deleted_at IS NULL;

COMMENT ON TABLE sources IS 'Configuration for all parser sources';
COMMENT ON COLUMN sources.config IS 'Source-specific configuration as JSON';
COMMENT ON COLUMN sources.deleted_at IS 'Soft delete timestamp';
