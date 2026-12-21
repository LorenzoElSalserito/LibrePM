-- Code repositories and their links to tasks (SQLite V84). Idempotent: a database provisioned from SQLite V84 or later
-- already has the tables. Removal goes with the project, the repository and the task in the services.
CREATE TABLE IF NOT EXISTS code_repositories (
    id VARCHAR(191) NOT NULL PRIMARY KEY,
    project_id VARCHAR(191) NOT NULL,
    name VARCHAR(120) NOT NULL,
    kind VARCHAR(10) NOT NULL,
    local_path TEXT NULL,
    remote_path VARCHAR(255) NULL,
    base_url VARCHAR(255) NULL,
    webhook_enabled BOOLEAN NOT NULL DEFAULT 0,
    webhook_secret TEXT NULL,
    access_token TEXT NULL,
    last_synced_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    INDEX idx_code_repositories_project (project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS code_links (
    id VARCHAR(191) NOT NULL PRIMARY KEY,
    repository_id VARCHAR(191) NOT NULL,
    project_id VARCHAR(191) NOT NULL,
    task_id VARCHAR(191) NOT NULL,
    kind VARCHAR(20) NOT NULL,
    external_id VARCHAR(191) NOT NULL,
    title VARCHAR(255) NULL,
    url TEXT NULL,
    state VARCHAR(10) NULL,
    author VARCHAR(120) NULL,
    occurred_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    UNIQUE KEY uk_code_links (repository_id, kind, external_id, task_id),
    INDEX idx_code_links_task (task_id),
    INDEX idx_code_links_project (project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
