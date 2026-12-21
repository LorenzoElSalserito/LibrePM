-- Differences found after a workspace import (SQLite V86). Idempotent: a database provisioned from SQLite V86 or later
-- already has the table. Removal goes with the project and the profile in the services.
CREATE TABLE IF NOT EXISTS import_recovery_cases (
    id VARCHAR(191) NOT NULL PRIMARY KEY,
    user_id VARCHAR(191) NOT NULL,
    batch_id VARCHAR(191) NOT NULL,
    project_id VARCHAR(191) NULL,
    entity_type VARCHAR(20) NOT NULL,
    entity_id VARCHAR(191) NOT NULL,
    field VARCHAR(40) NOT NULL,
    expected LONGTEXT NULL,
    actual LONGTEXT NULL,
    status VARCHAR(20) NOT NULL,
    resolution LONGTEXT NULL,
    created_at DATETIME(6) NOT NULL,
    resolved_at DATETIME(6) NULL,
    resolved_by VARCHAR(191) NULL,
    INDEX idx_import_recovery_user_status (user_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
