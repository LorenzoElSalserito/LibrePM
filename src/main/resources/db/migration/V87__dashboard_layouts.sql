-- The widgets a person keeps on their dashboard, in order: one row per person, a JSON array of widget ids.
-- No row means the default layout.
CREATE TABLE dashboard_layouts (
    user_id TEXT PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    widgets TEXT NOT NULL,
    updated_at TIMESTAMP NOT NULL
);
