-- JPA owns the task/tag pair; association timestamps must also work when omitted.
CREATE TABLE task_tags_with_default (
    task_id TEXT NOT NULL,
    tag_id TEXT NOT NULL,
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (task_id, tag_id),
    FOREIGN KEY (task_id) REFERENCES tasks(id) ON DELETE CASCADE,
    FOREIGN KEY (tag_id) REFERENCES tags(id) ON DELETE CASCADE
);

INSERT INTO task_tags_with_default (task_id, tag_id, created_at)
SELECT task_id, tag_id, created_at FROM task_tags;

DROP TABLE task_tags;
ALTER TABLE task_tags_with_default RENAME TO task_tags;

CREATE INDEX idx_task_tags_task ON task_tags(task_id);
CREATE INDEX idx_task_tags_tag ON task_tags(tag_id);
