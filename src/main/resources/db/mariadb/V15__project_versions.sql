-- Versions of a project and the version of each task (SQLite V76). Only a new table and a new empty column.
-- Idempotent: a database provisioned from SQLite V76 or later already has them.
CREATE TABLE IF NOT EXISTS project_versions (
    id VARCHAR(191) NOT NULL PRIMARY KEY,
    project_id VARCHAR(191) NOT NULL,
    name VARCHAR(255) NOT NULL,
    description LONGTEXT NULL,
    target_date DATE NULL,
    status VARCHAR(10) NOT NULL DEFAULT 'PLANNED',
    released_on DATE NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    INDEX idx_project_versions_project (project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

ALTER TABLE tasks ADD COLUMN IF NOT EXISTS version_id VARCHAR(191) NULL;
CREATE INDEX IF NOT EXISTS idx_tasks_version ON tasks(version_id);
