-- Guided data review after upgrades (suite contract with AssociaGo, data review section).
-- Nothing an upgrade cannot place is dropped: it is parked or listed for the user to decide.
CREATE TABLE data_review_items (
    id VARCHAR(64) PRIMARY KEY,
    project_id VARCHAR(36),
    kind VARCHAR(64) NOT NULL,
    entity_type VARCHAR(64) NOT NULL,
    entity_id VARCHAR(64),
    related_id VARCHAR(64),
    details TEXT,
    status VARCHAR(16) NOT NULL DEFAULT 'OPEN',
    resolution TEXT,
    source VARCHAR(64),
    column_name VARCHAR(64),
    old_value TEXT,
    suggestion_json TEXT,
    resolved_by VARCHAR(36),
    migration_version VARCHAR(16),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at TIMESTAMP
);
CREATE INDEX idx_data_review_items_status ON data_review_items(project_id, status);

CREATE TABLE parked_rows (
    id VARCHAR(64) PRIMARY KEY,
    project_id VARCHAR(36),
    table_name VARCHAR(64) NOT NULL,
    row_id VARCHAR(64),
    reason TEXT NOT NULL,
    data TEXT NOT NULL,
    source VARCHAR(64),
    migration_version VARCHAR(16),
    resolution TEXT,
    parked_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- The previous upgrade (V69) placed sponsors and donors that were not used anywhere in the oldest project.
-- That placement was a guess: ask the user to confirm it or choose another project. Only rows that
-- existed before V69 ran, sit in the oldest project and still have no link are listed.
INSERT INTO data_review_items (id, project_id, kind, entity_type, entity_id, details, source, column_name, suggestion_json, migration_version)
SELECT 'v69-sponsor-' || s.id, s.project_id, 'PROJECT_ASSIGNED_BY_DEFAULT', 'sponsor', s.id, s.name, 'upgrade', 'project_id',
       '{"projectId":"' || s.project_id || '"}', '69'
FROM sponsors s
WHERE s.project_id = (SELECT p.id FROM projects p ORDER BY p.created_at LIMIT 1)
  AND (SELECT count(*) FROM projects) > 1
  AND NOT EXISTS (SELECT 1 FROM sponsor_commitments sc WHERE sc.sponsor_id = s.id)
  AND (s.created_at IS NULL OR
       (CASE WHEN typeof(s.created_at) IN ('integer', 'real') THEN s.created_at / 1000 ELSE CAST(strftime('%s', s.created_at) AS INTEGER) END)
       <= (SELECT CAST(strftime('%s', installed_on) AS INTEGER) FROM flyway_schema_history WHERE version = '69'));
INSERT INTO data_review_items (id, project_id, kind, entity_type, entity_id, details, source, column_name, suggestion_json, migration_version)
SELECT 'v69-donor-' || d.id, d.project_id, 'PROJECT_ASSIGNED_BY_DEFAULT', 'donor', d.id, d.name, 'upgrade', 'project_id',
       '{"projectId":"' || d.project_id || '"}', '69'
FROM donors d
WHERE d.project_id = (SELECT p.id FROM projects p ORDER BY p.created_at LIMIT 1)
  AND (SELECT count(*) FROM projects) > 1
  AND NOT EXISTS (SELECT 1 FROM donations dn WHERE dn.donor_id = d.id AND dn.project_id IS NOT NULL)
  AND (d.created_at IS NULL OR
       (CASE WHEN typeof(d.created_at) IN ('integer', 'real') THEN d.created_at / 1000 ELSE CAST(strftime('%s', d.created_at) AS INTEGER) END)
       <= (SELECT CAST(strftime('%s', installed_on) AS INTEGER) FROM flyway_schema_history WHERE version = '69'));
