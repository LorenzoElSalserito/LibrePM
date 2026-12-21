-- Declarative plugins: the manifest as accepted (data only, nothing runs), the projects that turned each plugin on,
-- and the values of the plugin fields on tasks. Removing a plugin removes all three.
CREATE TABLE plugins (
    id VARCHAR(100) PRIMARY KEY,
    name VARCHAR(80) NOT NULL,
    version VARCHAR(20) NOT NULL,
    manifest TEXT NOT NULL,
    installed_by TEXT,
    installed_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

CREATE TABLE plugin_projects (
    id TEXT PRIMARY KEY,
    plugin_id VARCHAR(100) NOT NULL REFERENCES plugins(id) ON DELETE CASCADE,
    project_id TEXT NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    enabled_by TEXT,
    enabled_at TIMESTAMP NOT NULL,
    UNIQUE (plugin_id, project_id)
);
CREATE INDEX idx_plugin_projects_project ON plugin_projects(project_id);

CREATE TABLE plugin_task_values (
    id TEXT PRIMARY KEY,
    plugin_id VARCHAR(100) NOT NULL REFERENCES plugins(id) ON DELETE CASCADE,
    project_id TEXT NOT NULL,
    task_id TEXT NOT NULL REFERENCES tasks(id) ON DELETE CASCADE,
    field_key VARCHAR(41) NOT NULL,
    value TEXT NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    UNIQUE (task_id, plugin_id, field_key)
);
CREATE INDEX idx_plugin_task_values_plugin ON plugin_task_values(plugin_id);
CREATE INDEX idx_plugin_task_values_project ON plugin_task_values(project_id);
