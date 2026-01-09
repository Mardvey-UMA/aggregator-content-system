-- Content Aggregator Database Initialization Script
-- This script runs automatically when the PostgreSQL container starts for the first time

-- Enable UUID extension
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- Enable pg_trgm for fuzzy text search
CREATE EXTENSION IF NOT EXISTS pg_trgm;

-- Enable unaccent for accent-insensitive search
CREATE EXTENSION IF NOT EXISTS unaccent;

-- Set timezone
SET timezone = 'UTC';

-- Configure full-text search for Russian language
ALTER DATABASE content_db SET default_text_search_config = 'pg_catalog.russian';

-- Create custom text search configuration for multilingual content
CREATE TEXT SEARCH CONFIGURATION contentagg_multilang (COPY = pg_catalog.simple);

-- Grant permissions
GRANT ALL PRIVILEGES ON DATABASE content_db TO contentagg;

-- Log initialization
DO $$
BEGIN
    RAISE NOTICE 'Content database initialized successfully at %', now();
END $$;
