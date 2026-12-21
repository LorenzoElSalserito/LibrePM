-- Project register numbers (SQLite V72). Idempotent: a database provisioned from SQLite V72 or later
-- already has the columns, the numbers and the indexes.
ALTER TABLE projects ADD COLUMN IF NOT EXISTS reference_year INT NULL;
ALTER TABLE projects ADD COLUMN IF NOT EXISTS reference_number INT NULL;
ALTER TABLE tasks ADD COLUMN IF NOT EXISTS reference_number INT NULL;

UPDATE projects AS p
JOIN (SELECT id, YEAR(created_at) AS y,
             ROW_NUMBER() OVER (PARTITION BY YEAR(created_at) ORDER BY created_at, id) AS n
      FROM projects) AS ranked ON ranked.id = p.id
SET p.reference_year = ranked.y, p.reference_number = ranked.n
WHERE p.reference_number IS NULL;

UPDATE tasks AS t
JOIN (SELECT id, ROW_NUMBER() OVER (PARTITION BY project_id ORDER BY created_at, id) AS n FROM tasks) AS ranked
  ON ranked.id = t.id
SET t.reference_number = ranked.n
WHERE t.reference_number IS NULL;

CREATE UNIQUE INDEX IF NOT EXISTS ux_projects_reference ON projects(reference_year, reference_number);
CREATE UNIQUE INDEX IF NOT EXISTS ux_tasks_reference ON tasks(project_id, reference_number);
