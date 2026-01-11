-- Create tables for parser service
-- liquibase formatted sql

-- Create parser_tasks table for scheduled parsing tasks
CREATE TABLE IF NOT EXISTS parser_tasks (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    source_id UUID NOT NULL,
    source_type VARCHAR(50) NOT NULL,
    task_type VARCHAR(50) NOT NULL,
    status VARCHAR(50) NOT NULL,
    scheduled_at TIMESTAMP NOT NULL,
    started_at TIMESTAMP,
    completed_at TIMESTAMP,
    error_message TEXT,
    retry_count INTEGER DEFAULT 0,
    created_at TIMESTAMP DEFAULT NOW() NOT NULL,
    updated_at TIMESTAMP DEFAULT NOW() NOT NULL
);

-- Create indexes
CREATE INDEX IF NOT EXISTS idx_parser_tasks_source_id
    ON parser_tasks(source_id);

CREATE INDEX IF NOT EXISTS idx_parser_tasks_status
    ON parser_tasks(status);

CREATE INDEX IF NOT EXISTS idx_parser_tasks_scheduled_at
    ON parser_tasks(scheduled_at);

-- Create indexes for scheduled queries
CREATE INDEX IF NOT EXISTS idx_parser_tasks_pending
    ON parser_tasks(status, scheduled_at)
    WHERE status = 'PENDING';

-- Create trigger for updated_at
CREATE OR REPLACE FUNCTION update_parser_tasks_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ language 'plpgsql';

CREATE TRIGGER update_parser_tasks_updated_at
    BEFORE UPDATE ON parser_tasks
    FOR EACH ROW
    EXECUTE FUNCTION update_parser_tasks_updated_at();

-- Add comments
COMMENT ON TABLE parser_tasks IS 'Scheduled parsing tasks for content sources';
COMMENT ON COLUMN parser_tasks.id IS 'Unique task identifier';
COMMENT ON COLUMN parser_tasks.source_id IS 'Reference to the source configuration';
COMMENT ON COLUMN parser_tasks.source_type IS 'Type of source (TELEGRAM_CHANNEL, HABR_COMPANY, etc.)';
COMMENT ON COLUMN parser_tasks.task_type IS 'Type of task (FETCH, PARSE, PROCESS)';
COMMENT ON COLUMN parser_tasks.status IS 'Task status (PENDING, RUNNING, COMPLETED, FAILED)';
COMMENT ON COLUMN parser_tasks.scheduled_at IS 'When the task is scheduled to run';
COMMENT ON COLUMN parser_tasks.started_at IS 'When the task actually started';
COMMENT ON COLUMN parser_tasks.completed_at IS 'When the task completed';
COMMENT ON COLUMN parser_tasks.error_message IS 'Error message if task failed';
COMMENT ON COLUMN parser_tasks.retry_count IS 'Number of retry attempts';
