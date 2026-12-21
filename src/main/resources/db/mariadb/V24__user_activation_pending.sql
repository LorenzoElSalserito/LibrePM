-- Profiles imported as «to be activated» (SQLite V85). Idempotent: a database provisioned from SQLite V85 or later
-- already has the column.
ALTER TABLE users ADD COLUMN IF NOT EXISTS activation_pending BOOLEAN NOT NULL DEFAULT FALSE;
