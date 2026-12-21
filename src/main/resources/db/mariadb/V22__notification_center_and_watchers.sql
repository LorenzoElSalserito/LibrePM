-- Notification center and watchers (SQLite V83). Idempotent: a database provisioned from SQLite V83 or later already
-- has the columns and the table.
ALTER TABLE notifications ADD COLUMN IF NOT EXISTS project_id VARCHAR(191) NULL;
ALTER TABLE notifications ADD COLUMN IF NOT EXISTS subject VARCHAR(255) NULL;
UPDATE notifications n JOIN tasks t ON t.id = n.reference_id SET n.project_id = t.project_id
 WHERE n.reference_type = 'TASK' AND n.project_id IS NULL;
UPDATE notifications SET project_id = reference_id WHERE reference_type IN ('PROJECT', 'OBLIGATIONS') AND project_id IS NULL;
CREATE INDEX IF NOT EXISTS idx_notif_recipient_created ON notifications(recipient_id, created_at);
CREATE INDEX IF NOT EXISTS idx_notif_project ON notifications(project_id);

CREATE TABLE IF NOT EXISTS watchers (
    id VARCHAR(191) NOT NULL PRIMARY KEY,
    user_id VARCHAR(191) NOT NULL,
    project_id VARCHAR(191) NOT NULL,
    entity_type VARCHAR(20) NOT NULL,
    entity_id VARCHAR(191) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    UNIQUE KEY uk_watchers_user_entity (user_id, entity_type, entity_id),
    INDEX idx_watchers_entity (entity_type, entity_id),
    INDEX idx_watchers_project (project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
