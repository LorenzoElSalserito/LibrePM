-- Preserve the existing column type and timestamps, including schemas converted from SQLite.
ALTER TABLE task_tags ALTER COLUMN created_at SET DEFAULT (CURRENT_TIMESTAMP);
