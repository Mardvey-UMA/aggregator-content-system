-- Create raw_content table for two-phase parsing
-- liquibase formatted sql

-- Raw content from external sources (future-proof storage)
CREATE TABLE IF NOT EXISTS raw_content (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    content_hash VARCHAR(64) NOT NULL,
    source_id UUID NOT NULL,
    source_type VARCHAR(50) NOT NULL,
    raw_data JSONB NOT NULL,                  -- Сырые данные от источника
    raw_media JSONB,                           -- Ссылки на оригинальные медиа
    downloaded_media JSONB,                    -- S3 пути после загрузки
    processing_status VARCHAR(50) DEFAULT 'PENDING',
    received_at TIMESTAMP NOT NULL DEFAULT NOW(),
    processed_at TIMESTAMP,
    error_message TEXT,
    retry_count INTEGER DEFAULT 0,
    created_at TIMESTAMP DEFAULT NOW() NOT NULL,
    updated_at TIMESTAMP DEFAULT NOW() NOT NULL,

    CONSTRAINT uk_raw_content_hash UNIQUE (content_hash),
    CONSTRAINT chk_raw_content_status CHECK (processing_status IN (
        'PENDING', 'PROCESSING', 'COMPLETED', 'FAILED', 'SKIPPED'
    ))
);

-- Индексы для pipeline
CREATE INDEX IF NOT EXISTS idx_raw_content_hash
    ON raw_content(content_hash);

CREATE INDEX IF NOT EXISTS idx_raw_content_source
    ON raw_content(source_id, source_type);

CREATE INDEX IF NOT EXISTS idx_raw_content_status
    ON raw_content(processing_status);

CREATE INDEX IF NOT EXISTS idx_raw_content_received
    ON raw_content(received_at DESC);

CREATE INDEX IF NOT EXISTS idx_raw_content_pending
    ON raw_content(processing_status, received_at)
    WHERE processing_status = 'PENDING';

CREATE INDEX IF NOT EXISTS idx_raw_content_retry
    ON raw_content(processing_status, retry_count, received_at)
    WHERE processing_status = 'FAILED' AND retry_count < 5;

-- Create trigger for updated_at
CREATE OR REPLACE FUNCTION update_raw_content_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ language 'plpgsql';

CREATE TRIGGER update_raw_content_updated_at
    BEFORE UPDATE ON raw_content
    FOR EACH ROW
    EXECUTE FUNCTION update_raw_content_updated_at();

-- Comments
COMMENT ON TABLE raw_content IS 'Raw content from external sources before processing';
COMMENT ON COLUMN raw_content.content_hash IS 'SHA-256 hash for deduplication';
COMMENT ON COLUMN raw_content.raw_data IS 'Original data from source in JSON format';
COMMENT ON COLUMN raw_content.raw_media IS 'Original media URLs from source';
COMMENT ON COLUMN raw_content.downloaded_media IS 'S3 paths after media download';
COMMENT ON COLUMN raw_content.processing_status IS 'PENDING, PROCESSING, COMPLETED, FAILED, SKIPPED';
