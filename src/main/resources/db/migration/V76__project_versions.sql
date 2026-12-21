-- Versions (releases) of a project and the version each task is planned for. Only a new table and a new empty
-- column: no existing row changes, every task stays without a version.
CREATE TABLE project_versions (
    id TEXT PRIMARY KEY,
    project_id TEXT NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    name TEXT NOT NULL,
    description TEXT,
    target_date DATE,
    status VARCHAR(10) NOT NULL DEFAULT 'PLANNED',
    released_on DATE,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);
CREATE INDEX idx_project_versions_project ON project_versions(project_id);

ALTER TABLE tasks ADD COLUMN version_id TEXT REFERENCES project_versions(id) ON DELETE SET NULL;
CREATE INDEX idx_tasks_version ON tasks(version_id);
