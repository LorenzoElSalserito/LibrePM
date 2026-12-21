-- Knowledge of a project: wiki pages in a tree with every saved version, and the register of project documents
-- (a document may satisfy a requirement of a grant call once approved). Only new tables: no existing row changes.
CREATE TABLE wiki_pages (
    id TEXT PRIMARY KEY,
    project_id TEXT NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    parent_id TEXT REFERENCES wiki_pages(id) ON DELETE SET NULL,
    title TEXT NOT NULL,
    content TEXT,
    position INTEGER NOT NULL DEFAULT 0,
    revision INTEGER NOT NULL DEFAULT 1,
    created_by TEXT,
    updated_by TEXT,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);
CREATE INDEX idx_wiki_pages_project ON wiki_pages(project_id, parent_id, position);

CREATE TABLE wiki_page_revisions (
    id TEXT PRIMARY KEY,
    page_id TEXT NOT NULL REFERENCES wiki_pages(id) ON DELETE CASCADE,
    number INTEGER NOT NULL,
    title TEXT NOT NULL,
    content TEXT,
    author_id TEXT,
    created_at TIMESTAMP NOT NULL,
    UNIQUE (page_id, number)
);

CREATE TABLE project_documents (
    id TEXT PRIMARY KEY,
    project_id TEXT NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    title TEXT NOT NULL,
    doc_type VARCHAR(20) NOT NULL DEFAULT 'OTHER',
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    version_label TEXT,
    owner_id TEXT,
    due_date DATE,
    asset_id TEXT REFERENCES assets(id) ON DELETE SET NULL,
    requirement_id TEXT REFERENCES call_requirements(id) ON DELETE SET NULL,
    description TEXT,
    created_by TEXT,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);
CREATE INDEX idx_project_documents_project ON project_documents(project_id);
CREATE INDEX idx_project_documents_requirement ON project_documents(requirement_id);

-- Catalog roles decide every permission of a member who has one: knowledge joins them, as meetings did in V81.
INSERT OR IGNORE INTO permission_policies (id, role_id, permission, created_at, updated_at, sync_status) VALUES
  ('pp-v82-member-knowledge-read', 'role-member', 'KNOWLEDGE_READ', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'LOCAL_ONLY'),
  ('pp-v82-lead-knowledge-read', 'role-lead', 'KNOWLEDGE_READ', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'LOCAL_ONLY'),
  ('pp-v82-planner-knowledge-read', 'role-planner', 'KNOWLEDGE_READ', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'LOCAL_ONLY'),
  ('pp-v82-finance-mgr-knowledge-read', 'role-finance-mgr', 'KNOWLEDGE_READ', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'LOCAL_ONLY'),
  ('pp-v82-grant-mgr-knowledge-read', 'role-grant-mgr', 'KNOWLEDGE_READ', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'LOCAL_ONLY'),
  ('pp-v82-admin-knowledge-read', 'role-admin', 'KNOWLEDGE_READ', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'LOCAL_ONLY'),
  ('pp-v82-member-knowledge-write', 'role-member', 'KNOWLEDGE_WRITE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'LOCAL_ONLY'),
  ('pp-v82-lead-knowledge-write', 'role-lead', 'KNOWLEDGE_WRITE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'LOCAL_ONLY'),
  ('pp-v82-planner-knowledge-write', 'role-planner', 'KNOWLEDGE_WRITE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'LOCAL_ONLY'),
  ('pp-v82-grant-mgr-knowledge-write', 'role-grant-mgr', 'KNOWLEDGE_WRITE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'LOCAL_ONLY'),
  ('pp-v82-admin-knowledge-write', 'role-admin', 'KNOWLEDGE_WRITE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'LOCAL_ONLY');
