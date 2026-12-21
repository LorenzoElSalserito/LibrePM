-- The spending share of a budget that warns the person responsible for the project, and the highest share already
-- reported. Idempotent: a database copied from SQLite already has the columns.
ALTER TABLE project_budgets ADD COLUMN IF NOT EXISTS alert_threshold INT NULL;
ALTER TABLE project_budgets ADD COLUMN IF NOT EXISTS alert_notified INT NULL;
