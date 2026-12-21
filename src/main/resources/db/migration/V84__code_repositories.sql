-- Code repositories of a project: a local Git folder read through the `git` command, or a GitHub repository or GitLab
-- project whose pull and merge requests reach LibrePM by signed webhook or on request. Secrets are stored encrypted.
CREATE TABLE code_repositories (
    id TEXT PRIMARY KEY,
    project_id TEXT NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    name VARCHAR(120) NOT NULL,
    kind VARCHAR(10) NOT NULL,
    local_path TEXT,
    remote_path VARCHAR(255),
    base_url VARCHAR(255),
    webhook_enabled BOOLEAN NOT NULL DEFAULT 0,
    webhook_secret TEXT,
    access_token TEXT,
    last_synced_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);
CREATE INDEX idx_code_repositories_project ON code_repositories(project_id);

-- A commit, branch, pull request or merge request that names a task (#123, LP#123, lp-123-… branch).
CREATE TABLE code_links (
    id TEXT PRIMARY KEY,
    repository_id TEXT NOT NULL REFERENCES code_repositories(id) ON DELETE CASCADE,
    project_id TEXT NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    task_id TEXT NOT NULL REFERENCES tasks(id) ON DELETE CASCADE,
    kind VARCHAR(20) NOT NULL,
    external_id VARCHAR(191) NOT NULL,
    title VARCHAR(255),
    url TEXT,
    state VARCHAR(10),
    author VARCHAR(120),
    occurred_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    UNIQUE (repository_id, kind, external_id, task_id)
);
CREATE INDEX idx_code_links_task ON code_links(task_id);
CREATE INDEX idx_code_links_project ON code_links(project_id);
