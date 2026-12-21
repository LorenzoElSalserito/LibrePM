-- Eligibility, origin of a call that started a project, obligation reminders (SQLite V79).
-- Idempotent: a database provisioned from SQLite V79 or later already has the columns.
ALTER TABLE call_requirements
    ADD COLUMN IF NOT EXISTS mandatory BOOLEAN DEFAULT TRUE;
ALTER TABLE grant_calls
    ADD COLUMN IF NOT EXISTS awarded_amount DOUBLE NULL,
    ADD COLUMN IF NOT EXISTS cofinancing_amount DOUBLE NULL,
    ADD COLUMN IF NOT EXISTS start_date DATE NULL,
    ADD COLUMN IF NOT EXISTS end_date DATE NULL,
    ADD COLUMN IF NOT EXISTS origin_app VARCHAR(32) NULL,
    ADD COLUMN IF NOT EXISTS origin_type VARCHAR(32) NULL,
    ADD COLUMN IF NOT EXISTS origin_id VARCHAR(191) NULL,
    ADD COLUMN IF NOT EXISTS origin_code VARCHAR(128) NULL,
    ADD COLUMN IF NOT EXISTS origin_label VARCHAR(255) NULL,
    ADD UNIQUE INDEX IF NOT EXISTS ux_grant_calls_origin (origin_app, origin_type, origin_id);
ALTER TABLE obligation_records
    ADD COLUMN IF NOT EXISTS remind_days_before INT NULL,
    ADD COLUMN IF NOT EXISTS reminded_for DATE NULL;

-- Overdue is worked out from the deadline, no longer stored.
UPDATE obligation_records SET status = 'PENDING' WHERE status = 'OVERDUE';
