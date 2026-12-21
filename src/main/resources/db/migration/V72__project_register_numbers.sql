-- Project register: LPM-year-number for projects (one sequence per year) and a number per task inside
-- its project. Existing rows are numbered in creation order; deleted rows keep their number, so numbers
-- are never reused. New rows are numbered by the application at creation.
ALTER TABLE projects ADD COLUMN reference_year INTEGER;
ALTER TABLE projects ADD COLUMN reference_number INTEGER;
ALTER TABLE tasks ADD COLUMN reference_number INTEGER;

-- created_at is ISO text; very old rows may hold epoch milliseconds (stored as digits in a TEXT column).
UPDATE projects SET reference_year = CAST(CASE
    WHEN typeof(created_at) IN ('integer', 'real') OR created_at NOT LIKE '%-%'
        THEN strftime('%Y', CAST(created_at AS INTEGER) / 1000, 'unixepoch')
    ELSE substr(created_at, 1, 4) END AS INTEGER);

UPDATE projects SET reference_number = (
    SELECT ranked.n FROM (
        SELECT id, ROW_NUMBER() OVER (PARTITION BY reference_year ORDER BY created_at, id) AS n FROM projects
    ) AS ranked WHERE ranked.id = projects.id);

UPDATE tasks SET reference_number = (
    SELECT ranked.n FROM (
        SELECT id, ROW_NUMBER() OVER (PARTITION BY project_id ORDER BY created_at, id) AS n FROM tasks
    ) AS ranked WHERE ranked.id = tasks.id);

CREATE UNIQUE INDEX ux_projects_reference ON projects(reference_year, reference_number);
CREATE UNIQUE INDEX ux_tasks_reference ON tasks(project_id, reference_number);
