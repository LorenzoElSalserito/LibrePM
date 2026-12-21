-- Sponsors and donors belong to the project that registered them; before, every project listed every record.
-- Existing rows take the project of their first commitment or donation; rows without any link go to the
-- oldest project, so no record disappears from a personal workspace.
ALTER TABLE sponsors ADD COLUMN project_id VARCHAR(36);
ALTER TABLE donors ADD COLUMN project_id VARCHAR(36);

UPDATE sponsors SET project_id = (
    SELECT sc.project_id FROM sponsor_commitments sc WHERE sc.sponsor_id = sponsors.id ORDER BY sc.id LIMIT 1)
WHERE project_id IS NULL;
UPDATE donors SET project_id = (
    SELECT d.project_id FROM donations d WHERE d.donor_id = donors.id AND d.project_id IS NOT NULL ORDER BY d.created_at LIMIT 1)
WHERE project_id IS NULL;
UPDATE sponsors SET project_id = (SELECT p.id FROM projects p ORDER BY p.created_at LIMIT 1) WHERE project_id IS NULL;
UPDATE donors SET project_id = (SELECT p.id FROM projects p ORDER BY p.created_at LIMIT 1) WHERE project_id IS NULL;

CREATE INDEX idx_sponsors_project ON sponsors(project_id);
CREATE INDEX idx_donors_project ON donors(project_id);
