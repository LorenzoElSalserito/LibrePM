-- Catalog roles decide every permission of a member who has one: meetings join them. Member, lead, planner and
-- admin read and change meetings; finance and grant managers read them. Sponsor Viewer and Auditor get none, as for
-- the general project read.
-- Idempotent: a database provisioned from SQLite V81 or later already has these rows.
INSERT IGNORE INTO permission_policies (id, role_id, permission, created_at, updated_at, sync_status) VALUES
  ('pp-v81-member-meeting-read', 'role-member', 'MEETING_READ', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v81-lead-meeting-read', 'role-lead', 'MEETING_READ', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v81-planner-meeting-read', 'role-planner', 'MEETING_READ', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v81-finance-mgr-meeting-read', 'role-finance-mgr', 'MEETING_READ', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v81-grant-mgr-meeting-read', 'role-grant-mgr', 'MEETING_READ', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v81-admin-meeting-read', 'role-admin', 'MEETING_READ', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v81-member-meeting-write', 'role-member', 'MEETING_WRITE', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v81-lead-meeting-write', 'role-lead', 'MEETING_WRITE', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v81-planner-meeting-write', 'role-planner', 'MEETING_WRITE', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v81-admin-meeting-write', 'role-admin', 'MEETING_WRITE', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY');
