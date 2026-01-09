-- Create sources table for managing content source configurations
-- liquibase formatted sql

CREATE TABLE IF NOT EXISTS sources (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    source_type VARCHAR(50) NOT NULL,
    name VARCHAR(255) NOT NULL,
    url VARCHAR(2048),
    update_frequency_minutes INTEGER DEFAULT 60 NOT NULL,
    is_active BOOLEAN DEFAULT true NOT NULL,
    parameters JSONB NOT NULL,
    created_at TIMESTAMP DEFAULT NOW() NOT NULL,
    updated_at TIMESTAMP DEFAULT NOW() NOT NULL
);

-- Create indexes for performance
CREATE INDEX IF NOT EXISTS idx_sources_type
    ON sources(source_type);

CREATE INDEX IF NOT EXISTS idx_sources_active
    ON sources(is_active);

CREATE INDEX IF NOT EXISTS idx_sources_type_active
    ON sources(source_type, is_active);

CREATE INDEX IF NOT EXISTS idx_sources_frequency
    ON sources(update_frequency_minutes);

-- Create trigger for updated_at
CREATE OR REPLACE FUNCTION update_sources_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ language 'plpgsql';

CREATE TRIGGER update_sources_updated_at
    BEFORE UPDATE ON sources
    FOR EACH ROW
    EXECUTE FUNCTION update_sources_updated_at();

-- Add constraints
ALTER TABLE sources
    ADD CONSTRAINT chk_sources_frequency_positive
    CHECK (update_frequency_minutes > 0);

ALTER TABLE sources
    ADD CONSTRAINT chk_sources_type_valid
    CHECK (source_type IN (
        'TELEGRAM_CHANNEL',
        'HABR_COMPANY',
        'HABR_USER',
        'HABR_HUB',
        'VCRU_NEWS',
        'VCRU_ARTICLE',
        'RSS_FEED'
    ));

-- Add comments
COMMENT ON TABLE sources IS 'Configuration table for content sources';
COMMENT ON COLUMN sources.id IS 'Unique identifier for the source';
COMMENT ON COLUMN sources.source_type IS 'Type of the source (TELEGRAM_CHANNEL, HABR_COMPANY, HABR_USER, HABR_HUB, VCRU_NEWS, VCRU_ARTICLE, RSS_FEED)';
COMMENT ON COLUMN sources.name IS 'Human-readable name of the source';
COMMENT ON COLUMN sources.url IS 'URL of the source (optional for some types)';
COMMENT ON COLUMN sources.update_frequency_minutes IS 'How often to fetch updates from this source (in minutes)';
COMMENT ON COLUMN sources.is_active IS 'Whether the source is currently active';
COMMENT ON COLUMN sources.parameters IS 'Source-specific configuration in JSONB format';
COMMENT ON COLUMN sources.created_at IS 'Timestamp when the source was created';
COMMENT ON COLUMN sources.updated_at IS 'Timestamp when the source was last updated';
