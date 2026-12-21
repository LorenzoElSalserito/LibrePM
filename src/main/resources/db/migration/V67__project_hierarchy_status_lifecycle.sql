-- Sprint 02: subprojects, manual project status and lifecycle stage.
-- Existing projects keep NULL status and stage ("not set"): no value is invented for them.
ALTER TABLE projects ADD COLUMN parent_project_id TEXT REFERENCES projects(id);
ALTER TABLE projects ADD COLUMN status VARCHAR(20);
ALTER TABLE projects ADD COLUMN lifecycle_stage VARCHAR(20);
CREATE INDEX idx_project_parent ON projects(parent_project_id);
