-- Register numbers handed out so far, one row per sequence (projects of a year, tasks of a project), read after an
-- update so a creation always sees the latest committed value. Creations of a sequence first lock a row that exists:
-- the project's own row for its tasks, the row 'lock:projects' below for projects. On a shared MariaDB database two
-- people creating at the same moment then queue instead of taking the same number.
CREATE TABLE reference_counters (
    counter_key VARCHAR(191) PRIMARY KEY,
    last_value INTEGER NOT NULL
);
INSERT INTO reference_counters (counter_key, last_value) VALUES ('lock:projects', 0);
