-- System roles decide every permission in their catalog. The project, message and evidence-write
-- permissions used by project routes were missing, so a member given any system role lost them.
-- Sponsor Viewer and Auditor get no general project read: it would open every file and report of the
-- project to them. They keep only the narrow permissions of their catalog.
-- Idempotent: a database provisioned from SQLite V71 or later already has these rows.
INSERT IGNORE INTO permission_policies (id, role_id, permission, created_at, updated_at, sync_status) VALUES
  ('pp-v71-member-project-read', 'role-member', 'PROJECT_READ', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v71-lead-project-read', 'role-lead', 'PROJECT_READ', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v71-planner-project-read', 'role-planner', 'PROJECT_READ', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v71-finance-mgr-project-read', 'role-finance-mgr', 'PROJECT_READ', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v71-grant-mgr-project-read', 'role-grant-mgr', 'PROJECT_READ', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v71-admin-project-read', 'role-admin', 'PROJECT_READ', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v71-lead-project-write', 'role-lead', 'PROJECT_WRITE', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v71-admin-project-write', 'role-admin', 'PROJECT_WRITE', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v71-member-messages-read', 'role-member', 'MESSAGES_READ', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v71-lead-messages-read', 'role-lead', 'MESSAGES_READ', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v71-planner-messages-read', 'role-planner', 'MESSAGES_READ', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v71-finance-mgr-messages-read', 'role-finance-mgr', 'MESSAGES_READ', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v71-grant-mgr-messages-read', 'role-grant-mgr', 'MESSAGES_READ', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v71-admin-messages-read', 'role-admin', 'MESSAGES_READ', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v71-member-messages-write', 'role-member', 'MESSAGES_WRITE', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v71-lead-messages-write', 'role-lead', 'MESSAGES_WRITE', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v71-planner-messages-write', 'role-planner', 'MESSAGES_WRITE', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v71-finance-mgr-messages-write', 'role-finance-mgr', 'MESSAGES_WRITE', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v71-grant-mgr-messages-write', 'role-grant-mgr', 'MESSAGES_WRITE', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v71-admin-messages-write', 'role-admin', 'MESSAGES_WRITE', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v71-lead-evidence-read', 'role-lead', 'EVIDENCE_READ', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v71-lead-evidence-write', 'role-lead', 'EVIDENCE_WRITE', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v71-admin-evidence-write', 'role-admin', 'EVIDENCE_WRITE', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY');
