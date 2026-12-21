-- Notification center: a notification knows its project (to filter by it, and to hide it from someone who no longer
-- reads the project) and the title of what it is about, so the app words it in the reader's language.
ALTER TABLE notifications ADD COLUMN project_id TEXT;
ALTER TABLE notifications ADD COLUMN subject TEXT;
UPDATE notifications SET project_id = (SELECT t.project_id FROM tasks t WHERE t.id = notifications.reference_id)
 WHERE reference_type = 'TASK';
UPDATE notifications SET project_id = reference_id WHERE reference_type IN ('PROJECT', 'OBLIGATIONS');
CREATE INDEX idx_notif_recipient_created ON notifications(recipient_id, created_at);
CREATE INDEX idx_notif_project ON notifications(project_id);

-- Who follows a task, wiki page, document, budget or grant call, to hear of its changes.
CREATE TABLE watchers (
    id TEXT PRIMARY KEY,
    user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    project_id TEXT NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    entity_type VARCHAR(20) NOT NULL,
    entity_id TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL,
    UNIQUE (user_id, entity_type, entity_id)
);
CREATE INDEX idx_watchers_entity ON watchers(entity_type, entity_id);
CREATE INDEX idx_watchers_project ON watchers(project_id);
