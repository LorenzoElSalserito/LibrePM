-- The kind of work a time entry records and how far along a task is (SQLite V77). Only new columns.
-- Idempotent: a database provisioned from SQLite V77 or later already has them.
ALTER TABLE time_entries ADD COLUMN IF NOT EXISTS activity VARCHAR(20) NOT NULL DEFAULT 'WORK';
ALTER TABLE tasks ADD COLUMN IF NOT EXISTS progress INT NULL;
