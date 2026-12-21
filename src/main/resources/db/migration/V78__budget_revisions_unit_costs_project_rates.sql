-- Budget revisions and project rates. Only new nullable columns: existing budgets, lines and rates keep their values.
-- source_line_id: the line of the approved budget that a revision line was copied from, so costs can follow it.
-- quantity, unit_cost: a planned amount worked out as quantity times unit cost, when both are given.
-- rate_cards.project_id: the project a rate belongs to; rates without a project are not applied to recorded time.
ALTER TABLE budget_lines ADD COLUMN source_line_id VARCHAR(36);
ALTER TABLE budget_lines ADD COLUMN quantity REAL;
ALTER TABLE budget_lines ADD COLUMN unit_cost REAL;
ALTER TABLE rate_cards ADD COLUMN project_id VARCHAR(36);
CREATE INDEX IF NOT EXISTS idx_rate_cards_project ON rate_cards(project_id, scope, scope_entity_id, effective_from);
