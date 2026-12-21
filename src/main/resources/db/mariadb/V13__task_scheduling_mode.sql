-- Scheduling mode of a task (SQLite V74). Only a new column is written. Idempotent: a database provisioned
-- from SQLite V74 or later already has it.
ALTER TABLE tasks ADD COLUMN IF NOT EXISTS scheduling_mode VARCHAR(10) NOT NULL DEFAULT 'AUTO';
