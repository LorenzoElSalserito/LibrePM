-- Sponsors and donors belong to the project that registered them (SQLite V69).
-- Idempotent: a database provisioned from SQLite V69 or later already has the columns.
ALTER TABLE sponsors
    ADD COLUMN IF NOT EXISTS project_id VARCHAR(191) NULL,
    ADD INDEX IF NOT EXISTS idx_sponsors_project (project_id);
ALTER TABLE donors
    ADD COLUMN IF NOT EXISTS project_id VARCHAR(191) NULL,
    ADD INDEX IF NOT EXISTS idx_donors_project (project_id);

UPDATE sponsors SET project_id = (
    SELECT sc.project_id FROM sponsor_commitments sc WHERE sc.sponsor_id = sponsors.id ORDER BY sc.id LIMIT 1)
WHERE project_id IS NULL;
UPDATE donors SET project_id = (
    SELECT d.project_id FROM donations d WHERE d.donor_id = donors.id AND d.project_id IS NOT NULL ORDER BY d.created_at LIMIT 1)
WHERE project_id IS NULL;
UPDATE sponsors SET project_id = (SELECT p.id FROM projects p ORDER BY p.created_at LIMIT 1) WHERE project_id IS NULL;
UPDATE donors SET project_id = (SELECT p.id FROM projects p ORDER BY p.created_at LIMIT 1) WHERE project_id IS NULL;
