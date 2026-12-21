-- Budget revisions and project rates (SQLite V78). Only new nullable columns.
-- Idempotent: a database provisioned from SQLite V78 or later already has them.
ALTER TABLE budget_lines ADD COLUMN IF NOT EXISTS source_line_id VARCHAR(36) NULL;
ALTER TABLE budget_lines ADD COLUMN IF NOT EXISTS quantity DOUBLE NULL;
ALTER TABLE budget_lines ADD COLUMN IF NOT EXISTS unit_cost DOUBLE NULL;
ALTER TABLE rate_cards ADD COLUMN IF NOT EXISTS project_id VARCHAR(36) NULL;
CREATE INDEX IF NOT EXISTS idx_rate_cards_project ON rate_cards(project_id, scope, scope_entity_id, effective_from);
