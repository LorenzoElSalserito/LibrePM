-- Sprint 03: non-scheduling relations between tasks (relates to, duplicates).
-- Parent/child and blocks stay on parent_task_id and task_blockers.
CREATE TABLE task_relations (
    id TEXT PRIMARY KEY,
    source_task_id TEXT NOT NULL REFERENCES tasks(id) ON DELETE CASCADE,
    target_task_id TEXT NOT NULL REFERENCES tasks(id) ON DELETE CASCADE,
    type VARCHAR(20) NOT NULL,
    created_by TEXT REFERENCES users(id),
    created_at TEXT NOT NULL,
    UNIQUE (source_task_id, target_task_id, type)
);
CREATE INDEX idx_task_relation_source ON task_relations(source_task_id);
CREATE INDEX idx_task_relation_target ON task_relations(target_task_id);
