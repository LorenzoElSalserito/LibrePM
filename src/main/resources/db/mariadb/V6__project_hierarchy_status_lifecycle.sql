-- Sprint 02: subprojects, manual project status and lifecycle stage.
-- Idempotent: a database provisioned from SQLite V67 or later already has the columns.
ALTER TABLE projects
    ADD COLUMN IF NOT EXISTS parent_project_id VARCHAR(191) NULL,
    ADD COLUMN IF NOT EXISTS status VARCHAR(20) NULL,
    ADD COLUMN IF NOT EXISTS lifecycle_stage VARCHAR(20) NULL,
    ADD INDEX IF NOT EXISTS idx_project_parent (parent_project_id);
