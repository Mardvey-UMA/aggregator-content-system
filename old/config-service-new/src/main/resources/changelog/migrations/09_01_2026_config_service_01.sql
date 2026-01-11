-- Create sources table for managing content source configurations
-- liquibase formatted sql

-- Create sources table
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

-- Create indexes for performance
CREATE INDEX IF NOT EXISTS idx_sources_enabled
    ON sources(enabled)
    WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_sources_type
    ON sources(source_type)
    WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_sources_type_enabled
    ON sources(source_type, enabled)
    WHERE deleted_at IS NULL;

-- Create trigger for updated_at
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ language 'plpgsql';

CREATE TRIGGER update_sources_updated_at
    BEFORE UPDATE ON sources
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();

-- Add comments
COMMENT ON TABLE sources IS 'Configuration table for content sources';
COMMENT ON COLUMN sources.id IS 'Unique identifier for the source';
COMMENT ON COLUMN sources.source_type IS 'Type of the source (TELEGRAM_CHANNEL, HABR_COMPANY, etc.)';
COMMENT ON COLUMN sources.source_name IS 'Human-readable name of the source';
COMMENT ON COLUMN sources.enabled IS 'Whether the source is active';
COMMENT ON COLUMN sources.config IS 'Source-specific configuration in JSONB format';
COMMENT ON COLUMN sources.deleted_at IS 'Soft delete timestamp';
