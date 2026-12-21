-- Role registry. Only new columns are written: no existing row is deleted or changed.
-- The catalog roles shipped with LibrePM cannot be changed through the API; a custom role remembers who created it
-- (only that person may change it).
ALTER TABLE roles ADD COLUMN is_system BOOLEAN NOT NULL DEFAULT 0;
ALTER TABLE roles ADD COLUMN created_by TEXT;
UPDATE roles SET is_system = 1 WHERE id IN ('role-member', 'role-lead', 'role-planner', 'role-finance-mgr',
    'role-grant-mgr', 'role-sponsor-viewer', 'role-auditor', 'role-admin', 'role-owner', 'role-editor', 'role-viewer');

-- role-owner, role-editor and role-viewer only repeated the project roles, with marker permissions (OWNER, EDITOR,
-- VIEWER) that no check knows: a member given one of them lost every permission, even reading the project. They are
-- retired: no longer offered, and a member who still carries one keeps the permissions of the project role. Their
-- rows stay as they are, like the first-version permissions written as "task:create", which no check reads.
ALTER TABLE roles ADD COLUMN retired BOOLEAN NOT NULL DEFAULT 0;
UPDATE roles SET retired = 1 WHERE id IN ('role-owner', 'role-editor', 'role-viewer');

-- Modules a user has switched on. NULL means every module, as before this version: modules are hidden only after
-- the user chooses a workspace profile or switches a module off.
ALTER TABLE users ADD COLUMN modules_json TEXT;
