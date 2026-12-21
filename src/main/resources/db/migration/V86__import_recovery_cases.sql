-- Differences found after a workspace import between the file and what was saved: each one stays open (DA_VERIFICARE)
-- until the person corrects it and a new check confirms it. The source value is kept to guide the correction.
CREATE TABLE import_recovery_cases (
    id TEXT PRIMARY KEY,
    user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    batch_id TEXT NOT NULL,
    project_id TEXT REFERENCES projects(id) ON DELETE CASCADE,
    entity_type VARCHAR(20) NOT NULL,
    entity_id TEXT NOT NULL,
    field VARCHAR(40) NOT NULL,
    expected TEXT,
    actual TEXT,
    status VARCHAR(20) NOT NULL,
    resolution TEXT,
    created_at TIMESTAMP NOT NULL,
    resolved_at TIMESTAMP,
    resolved_by TEXT
);
CREATE INDEX idx_import_recovery_user_status ON import_recovery_cases(user_id, status);
