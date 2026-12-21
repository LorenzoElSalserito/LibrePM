-- Sprints of a project, the sprint of each task, WIP limits of the board, the allowed status changes of each
-- task type and the task types a project offers. Only new tables and new empty columns: no existing row changes,
-- every task stays in the backlog (no sprint), every type stays free to change status as before, every project
-- keeps every type.
CREATE TABLE sprints (
    id TEXT PRIMARY KEY,
    project_id TEXT NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    name TEXT NOT NULL,
    goal TEXT,
    start_date DATE,
    end_date DATE,
    capacity_hours REAL,
    status VARCHAR(10) NOT NULL DEFAULT 'PLANNED',
    retrospective TEXT,
    summary_json TEXT,
    closed_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);
CREATE INDEX idx_sprints_project ON sprints(project_id);

ALTER TABLE tasks ADD COLUMN sprint_id TEXT REFERENCES sprints(id) ON DELETE SET NULL;
CREATE INDEX idx_tasks_sprint ON tasks(sprint_id);

CREATE TABLE project_wip_limits (
    id TEXT PRIMARY KEY,
    project_id TEXT NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    status_id TEXT NOT NULL REFERENCES task_statuses(id) ON DELETE CASCADE,
    wip_limit INTEGER NOT NULL,
    UNIQUE (project_id, status_id)
);

CREATE TABLE workflow_transitions (
    id TEXT PRIMARY KEY,
    task_type VARCHAR(20) NOT NULL,
    from_status_id TEXT NOT NULL REFERENCES task_statuses(id) ON DELETE CASCADE,
    to_status_id TEXT NOT NULL REFERENCES task_statuses(id) ON DELETE CASCADE,
    UNIQUE (task_type, from_status_id, to_status_id)
);

ALTER TABLE projects ADD COLUMN enabled_task_types TEXT;
