-- Declarative plugins (SQLite V92). Idempotent: a database provisioned from SQLite V92 or later already has the
-- tables. Removal goes with the plugin, the project and the task in the services.
CREATE TABLE IF NOT EXISTS plugins (
    id VARCHAR(100) NOT NULL PRIMARY KEY,
    name VARCHAR(80) NOT NULL,
    version VARCHAR(20) NOT NULL,
    manifest LONGTEXT NOT NULL,
    installed_by VARCHAR(191) NULL,
    installed_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS plugin_projects (
    id VARCHAR(191) NOT NULL PRIMARY KEY,
    plugin_id VARCHAR(100) NOT NULL,
    project_id VARCHAR(191) NOT NULL,
    enabled_by VARCHAR(191) NULL,
    enabled_at DATETIME(6) NOT NULL,
    UNIQUE KEY uk_plugin_projects (plugin_id, project_id),
    INDEX idx_plugin_projects_project (project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS plugin_task_values (
    id VARCHAR(191) NOT NULL PRIMARY KEY,
    plugin_id VARCHAR(100) NOT NULL,
    project_id VARCHAR(191) NOT NULL,
    task_id VARCHAR(191) NOT NULL,
    field_key VARCHAR(41) NOT NULL,
    value TEXT NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    UNIQUE KEY uk_plugin_task_values (task_id, plugin_id, field_key),
    INDEX idx_plugin_task_values_plugin (plugin_id),
    INDEX idx_plugin_task_values_project (project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
