-- Meetings of a project (SQLite V80): series, meetings, agenda sections and items, participants, actions, and the
-- meeting of a decision. Only new tables and two new empty columns. Idempotent: a database provisioned from SQLite
-- V80 or later already has them.
CREATE TABLE IF NOT EXISTS meeting_series (
    id VARCHAR(191) NOT NULL PRIMARY KEY,
    project_id VARCHAR(191) NOT NULL,
    frequency VARCHAR(10) NOT NULL,
    interval_count INT NOT NULL DEFAULT 1,
    until_date DATE NULL,
    occurrence_count INT NULL,
    created_at DATETIME(6) NOT NULL,
    INDEX idx_meeting_series_project (project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS meetings (
    id VARCHAR(191) NOT NULL PRIMARY KEY,
    project_id VARCHAR(191) NOT NULL,
    series_id VARCHAR(191) NULL,
    title VARCHAR(255) NOT NULL,
    starts_at DATETIME(6) NOT NULL,
    ends_at DATETIME(6) NOT NULL,
    location VARCHAR(500) NULL,
    description LONGTEXT NULL,
    status VARCHAR(10) NOT NULL DEFAULT 'PLANNED',
    minutes LONGTEXT NULL,
    created_by VARCHAR(191) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    INDEX idx_meetings_project_start (project_id, starts_at),
    INDEX idx_meetings_series (series_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS meeting_agenda_sections (
    id VARCHAR(191) NOT NULL PRIMARY KEY,
    meeting_id VARCHAR(191) NOT NULL,
    title VARCHAR(255) NOT NULL,
    position INT NOT NULL DEFAULT 0,
    INDEX idx_meeting_sections_meeting (meeting_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS meeting_agenda_items (
    id VARCHAR(191) NOT NULL PRIMARY KEY,
    meeting_id VARCHAR(191) NOT NULL,
    section_id VARCHAR(191) NOT NULL,
    title VARCHAR(255) NOT NULL,
    duration_minutes INT NULL,
    presenter VARCHAR(255) NULL,
    notes LONGTEXT NULL,
    minutes LONGTEXT NULL,
    task_id VARCHAR(191) NULL,
    position INT NOT NULL DEFAULT 0,
    INDEX idx_meeting_items_meeting (meeting_id),
    INDEX idx_meeting_items_section (section_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS meeting_participants (
    id VARCHAR(191) NOT NULL PRIMARY KEY,
    meeting_id VARCHAR(191) NOT NULL,
    user_id VARCHAR(191) NULL,
    name VARCHAR(255) NULL,
    attendance VARCHAR(10) NOT NULL DEFAULT 'INVITED',
    INDEX idx_meeting_participants_meeting (meeting_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS meeting_actions (
    id VARCHAR(191) NOT NULL PRIMARY KEY,
    meeting_id VARCHAR(191) NOT NULL,
    agenda_item_id VARCHAR(191) NULL,
    task_id VARCHAR(191) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    INDEX idx_meeting_actions_meeting (meeting_id),
    INDEX idx_meeting_actions_task (task_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

ALTER TABLE decision_log ADD COLUMN IF NOT EXISTS meeting_id VARCHAR(191) NULL;
ALTER TABLE decision_log ADD COLUMN IF NOT EXISTS agenda_item_id VARCHAR(191) NULL;
CREATE INDEX IF NOT EXISTS idx_decision_log_meeting ON decision_log(meeting_id);
