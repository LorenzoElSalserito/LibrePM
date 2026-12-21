-- The spending share of a budget that warns the person responsible for the project, and the highest share already
-- reported, so each threshold is reported once until spending falls back below it. NULL threshold = 80 %.
ALTER TABLE project_budgets ADD COLUMN alert_threshold INTEGER;
ALTER TABLE project_budgets ADD COLUMN alert_notified INTEGER;
