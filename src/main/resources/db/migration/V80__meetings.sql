-- Meetings of a project: one-off or from a weekly or monthly series, with an agenda in sections, participants,
-- minutes, decisions and actions. Only new tables and two new empty columns: no existing row changes.
CREATE TABLE meeting_series (
    id TEXT PRIMARY KEY,
    project_id TEXT NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    frequency VARCHAR(10) NOT NULL,
    interval_count INTEGER NOT NULL DEFAULT 1,
    until_date DATE,
    occurrence_count INTEGER,
    created_at TIMESTAMP NOT NULL
);
CREATE INDEX idx_meeting_series_project ON meeting_series(project_id);

CREATE TABLE meetings (
    id TEXT PRIMARY KEY,
    project_id TEXT NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    series_id TEXT REFERENCES meeting_series(id) ON DELETE SET NULL,
    title TEXT NOT NULL,
    starts_at TIMESTAMP NOT NULL,
    ends_at TIMESTAMP NOT NULL,
    location TEXT,
    description TEXT,
    status VARCHAR(10) NOT NULL DEFAULT 'PLANNED',
    minutes TEXT,
    created_by TEXT,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);
CREATE INDEX idx_meetings_project_start ON meetings(project_id, starts_at);
CREATE INDEX idx_meetings_series ON meetings(series_id);

CREATE TABLE meeting_agenda_sections (
    id TEXT PRIMARY KEY,
    meeting_id TEXT NOT NULL REFERENCES meetings(id) ON DELETE CASCADE,
    title TEXT NOT NULL,
    position INTEGER NOT NULL DEFAULT 0
);
CREATE INDEX idx_meeting_sections_meeting ON meeting_agenda_sections(meeting_id);

CREATE TABLE meeting_agenda_items (
    id TEXT PRIMARY KEY,
    meeting_id TEXT NOT NULL REFERENCES meetings(id) ON DELETE CASCADE,
    section_id TEXT NOT NULL REFERENCES meeting_agenda_sections(id) ON DELETE CASCADE,
    title TEXT NOT NULL,
    duration_minutes INTEGER,
    presenter TEXT,
    notes TEXT,
    minutes TEXT,
    task_id TEXT REFERENCES tasks(id) ON DELETE SET NULL,
    position INTEGER NOT NULL DEFAULT 0
);
CREATE INDEX idx_meeting_items_meeting ON meeting_agenda_items(meeting_id);
CREATE INDEX idx_meeting_items_section ON meeting_agenda_items(section_id);

CREATE TABLE meeting_participants (
    id TEXT PRIMARY KEY,
    meeting_id TEXT NOT NULL REFERENCES meetings(id) ON DELETE CASCADE,
    user_id TEXT REFERENCES users(id) ON DELETE SET NULL,
    name TEXT,
    attendance VARCHAR(10) NOT NULL DEFAULT 'INVITED'
);
CREATE INDEX idx_meeting_participants_meeting ON meeting_participants(meeting_id);

CREATE TABLE meeting_actions (
    id TEXT PRIMARY KEY,
    meeting_id TEXT NOT NULL REFERENCES meetings(id) ON DELETE CASCADE,
    agenda_item_id TEXT REFERENCES meeting_agenda_items(id) ON DELETE SET NULL,
    task_id TEXT NOT NULL REFERENCES tasks(id) ON DELETE CASCADE,
    created_at TIMESTAMP NOT NULL
);
CREATE INDEX idx_meeting_actions_meeting ON meeting_actions(meeting_id);
CREATE INDEX idx_meeting_actions_task ON meeting_actions(task_id);

-- A decision can come from a meeting and one of its agenda items.
ALTER TABLE decision_log ADD COLUMN meeting_id TEXT REFERENCES meetings(id) ON DELETE SET NULL;
ALTER TABLE decision_log ADD COLUMN agenda_item_id TEXT REFERENCES meeting_agenda_items(id) ON DELETE SET NULL;
CREATE INDEX idx_decision_log_meeting ON decision_log(meeting_id);
