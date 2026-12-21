-- Role registry and user modules (SQLite V73). Only new columns are written. Idempotent: a database provisioned
-- from SQLite V73 or later already has the columns and their values.
ALTER TABLE roles ADD COLUMN IF NOT EXISTS is_system BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE roles ADD COLUMN IF NOT EXISTS created_by VARCHAR(36) NULL;
UPDATE roles SET is_system = TRUE WHERE id IN ('role-member', 'role-lead', 'role-planner', 'role-finance-mgr',
    'role-grant-mgr', 'role-sponsor-viewer', 'role-auditor', 'role-admin', 'role-owner', 'role-editor', 'role-viewer');
ALTER TABLE roles ADD COLUMN IF NOT EXISTS retired BOOLEAN NOT NULL DEFAULT FALSE;
UPDATE roles SET retired = TRUE WHERE id IN ('role-owner', 'role-editor', 'role-viewer');
ALTER TABLE users ADD COLUMN IF NOT EXISTS modules_json LONGTEXT NULL;
