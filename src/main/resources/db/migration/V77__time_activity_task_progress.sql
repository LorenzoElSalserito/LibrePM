-- The kind of work a time entry records, and how far along a task is. Only new columns: every existing entry counts
-- as ordinary work, and no task gets a progress it was not given.
ALTER TABLE time_entries ADD COLUMN activity VARCHAR(20) NOT NULL DEFAULT 'WORK';
ALTER TABLE tasks ADD COLUMN progress INTEGER;
