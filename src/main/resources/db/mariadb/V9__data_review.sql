-- Guided data review after upgrades (SQLite V70). Idempotent: a database provisioned from
-- SQLite V70 or later already has the tables and the review items.
CREATE TABLE IF NOT EXISTS data_review_items (
    id VARCHAR(64) NOT NULL PRIMARY KEY,
    project_id VARCHAR(191) NULL,
    kind VARCHAR(64) NOT NULL,
    entity_type VARCHAR(64) NOT NULL,
    entity_id VARCHAR(64) NULL,
    related_id VARCHAR(64) NULL,
    details TEXT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'OPEN',
    resolution TEXT NULL,
    source VARCHAR(64) NULL,
    column_name VARCHAR(64) NULL,
    old_value TEXT NULL,
    suggestion_json TEXT NULL,
    resolved_by VARCHAR(191) NULL,
    migration_version VARCHAR(16) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    resolved_at DATETIME(6) NULL,
    INDEX idx_data_review_items_status (project_id, status)
);
CREATE TABLE IF NOT EXISTS parked_rows (
    id VARCHAR(64) NOT NULL PRIMARY KEY,
    project_id VARCHAR(191) NULL,
    table_name VARCHAR(64) NOT NULL,
    row_id VARCHAR(64) NULL,
    reason TEXT NOT NULL,
    data LONGTEXT NOT NULL,
    source VARCHAR(64) NULL,
    migration_version VARCHAR(16) NULL,
    resolution TEXT NULL,
    parked_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
);

-- Sponsors and donors placed in the oldest project because nothing linked them: ask the user.
-- The placement happened in SQLite V69 when the data came from such a database, otherwise in MariaDB V8.
-- Data that came from SQLite V70 or later already carries its review items, copied with it.
INSERT IGNORE INTO data_review_items (id, project_id, kind, entity_type, entity_id, details, source, column_name, suggestion_json, migration_version)
SELECT CONCAT('v69-sponsor-', s.id), s.project_id, 'PROJECT_ASSIGNED_BY_DEFAULT', 'sponsor', s.id, s.name, 'upgrade', 'project_id',
       CONCAT('{"projectId":"', s.project_id, '"}'), '69'
FROM sponsors s
WHERE s.project_id = (SELECT p.id FROM projects p ORDER BY p.created_at LIMIT 1)
  AND (SELECT count(*) FROM projects) > 1
  AND NOT EXISTS (SELECT 1 FROM sponsor_commitments sc WHERE sc.sponsor_id = s.id)
  AND NOT EXISTS (SELECT 1 FROM flyway_schema_history h WHERE h.version = '70')
  AND (s.created_at IS NULL OR s.created_at <= COALESCE(
      (SELECT h.installed_on FROM flyway_schema_history h WHERE h.version = '69'),
      (SELECT m.installed_on FROM flyway_mariadb_schema_history m WHERE m.version = '8')));
INSERT IGNORE INTO data_review_items (id, project_id, kind, entity_type, entity_id, details, source, column_name, suggestion_json, migration_version)
SELECT CONCAT('v69-donor-', d.id), d.project_id, 'PROJECT_ASSIGNED_BY_DEFAULT', 'donor', d.id, d.name, 'upgrade', 'project_id',
       CONCAT('{"projectId":"', d.project_id, '"}'), '69'
FROM donors d
WHERE d.project_id = (SELECT p.id FROM projects p ORDER BY p.created_at LIMIT 1)
  AND (SELECT count(*) FROM projects) > 1
  AND NOT EXISTS (SELECT 1 FROM donations dn WHERE dn.donor_id = d.id AND dn.project_id IS NOT NULL)
  AND NOT EXISTS (SELECT 1 FROM flyway_schema_history h WHERE h.version = '70')
  AND (d.created_at IS NULL OR d.created_at <= COALESCE(
      (SELECT h.installed_on FROM flyway_schema_history h WHERE h.version = '69'),
      (SELECT m.installed_on FROM flyway_mariadb_schema_history m WHERE m.version = '8')));
