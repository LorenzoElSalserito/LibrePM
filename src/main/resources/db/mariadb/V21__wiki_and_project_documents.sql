-- Knowledge of a project (SQLite V82): wiki pages with their versions and the register of project documents, and the
-- knowledge permissions of catalog roles. Idempotent: a database provisioned from SQLite V82 or later already has them.
CREATE TABLE IF NOT EXISTS wiki_pages (
    id VARCHAR(191) NOT NULL PRIMARY KEY,
    project_id VARCHAR(191) NOT NULL,
    parent_id VARCHAR(191) NULL,
    title VARCHAR(255) NOT NULL,
    content LONGTEXT NULL,
    position INT NOT NULL DEFAULT 0,
    revision INT NOT NULL DEFAULT 1,
    created_by VARCHAR(191) NULL,
    updated_by VARCHAR(191) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    INDEX idx_wiki_pages_project (project_id, parent_id, position)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS wiki_page_revisions (
    id VARCHAR(191) NOT NULL PRIMARY KEY,
    page_id VARCHAR(191) NOT NULL,
    number INT NOT NULL,
    title VARCHAR(255) NOT NULL,
    content LONGTEXT NULL,
    author_id VARCHAR(191) NULL,
    created_at DATETIME(6) NOT NULL,
    UNIQUE KEY ux_wiki_page_revisions_number (page_id, number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS project_documents (
    id VARCHAR(191) NOT NULL PRIMARY KEY,
    project_id VARCHAR(191) NOT NULL,
    title VARCHAR(255) NOT NULL,
    doc_type VARCHAR(20) NOT NULL DEFAULT 'OTHER',
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    version_label VARCHAR(50) NULL,
    owner_id VARCHAR(191) NULL,
    due_date DATE NULL,
    asset_id VARCHAR(191) NULL,
    requirement_id VARCHAR(191) NULL,
    description LONGTEXT NULL,
    created_by VARCHAR(191) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    INDEX idx_project_documents_project (project_id),
    INDEX idx_project_documents_requirement (requirement_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO permission_policies (id, role_id, permission, created_at, updated_at, sync_status) VALUES
  ('pp-v82-member-knowledge-read', 'role-member', 'KNOWLEDGE_READ', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v82-lead-knowledge-read', 'role-lead', 'KNOWLEDGE_READ', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v82-planner-knowledge-read', 'role-planner', 'KNOWLEDGE_READ', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v82-finance-mgr-knowledge-read', 'role-finance-mgr', 'KNOWLEDGE_READ', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v82-grant-mgr-knowledge-read', 'role-grant-mgr', 'KNOWLEDGE_READ', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v82-admin-knowledge-read', 'role-admin', 'KNOWLEDGE_READ', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v82-member-knowledge-write', 'role-member', 'KNOWLEDGE_WRITE', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v82-lead-knowledge-write', 'role-lead', 'KNOWLEDGE_WRITE', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v82-planner-knowledge-write', 'role-planner', 'KNOWLEDGE_WRITE', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v82-grant-mgr-knowledge-write', 'role-grant-mgr', 'KNOWLEDGE_WRITE', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY'),
  ('pp-v82-admin-knowledge-write', 'role-admin', 'KNOWLEDGE_WRITE', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 'LOCAL_ONLY');
