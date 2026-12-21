-- Sprint 03: task relations. The table may already exist after provisioning from SQLite V68 or later.
CREATE TABLE IF NOT EXISTS task_relations (
    id VARCHAR(191) NOT NULL PRIMARY KEY,
    source_task_id VARCHAR(191) NOT NULL,
    target_task_id VARCHAR(191) NOT NULL,
    type VARCHAR(20) NOT NULL,
    created_by VARCHAR(191) NULL,
    created_at DATETIME(6) NOT NULL,
    UNIQUE KEY uk_task_relation (source_task_id, target_task_id, type),
    INDEX idx_task_relation_source (source_task_id),
    INDEX idx_task_relation_target (target_task_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
