-- Config Service Database Initialization Script
-- This script runs automatically when the PostgreSQL container starts for the first time

-- Enable UUID extension
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- Enable pg_trgm for text search
CREATE EXTENSION IF NOT EXISTS pg_trgm;

-- Set timezone
SET timezone = 'UTC';

-- Create sources table (will be managed by Flyway migrations in the application)
-- This is just a placeholder to ensure the database is properly initialized

-- Grant permissions
GRANT ALL PRIVILEGES ON DATABASE config_db TO contentagg;

-- Log initialization
DO $$
BEGIN
    RAISE NOTICE 'Config database initialized successfully at %', now();
END $$;
