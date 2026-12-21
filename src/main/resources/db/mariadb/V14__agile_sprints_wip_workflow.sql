-- Sprints, WIP limits, workflow transitions and project task types (SQLite V75). Only new tables and new empty
-- columns. Idempotent: a database provisioned from SQLite V75 or later already has them.
CREATE TABLE IF NOT EXISTS sprints (
    id VARCHAR(191) NOT NULL PRIMARY KEY,
    project_id VARCHAR(191) NOT NULL,
    name VARCHAR(255) NOT NULL,
    goal LONGTEXT NULL,
    start_date DATE NULL,
    end_date DATE NULL,
    capacity_hours DOUBLE NULL,
    status VARCHAR(10) NOT NULL DEFAULT 'PLANNED',
    retrospective LONGTEXT NULL,
    summary_json LONGTEXT NULL,
    closed_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    INDEX idx_sprints_project (project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

ALTER TABLE tasks ADD COLUMN IF NOT EXISTS sprint_id VARCHAR(191) NULL;
CREATE INDEX IF NOT EXISTS idx_tasks_sprint ON tasks(sprint_id);

CREATE TABLE IF NOT EXISTS project_wip_limits (
    id VARCHAR(191) NOT NULL PRIMARY KEY,
    project_id VARCHAR(191) NOT NULL,
    status_id VARCHAR(191) NOT NULL,
    wip_limit INT NOT NULL,
    UNIQUE KEY uk_project_wip_limit (project_id, status_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS workflow_transitions (
    id VARCHAR(191) NOT NULL PRIMARY KEY,
    task_type VARCHAR(20) NOT NULL,
    from_status_id VARCHAR(191) NOT NULL,
    to_status_id VARCHAR(191) NOT NULL,
    UNIQUE KEY uk_workflow_transition (task_type, from_status_id, to_status_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

ALTER TABLE projects ADD COLUMN IF NOT EXISTS enabled_task_types LONGTEXT NULL;
