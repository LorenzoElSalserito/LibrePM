-- Local API personal tokens (SQLite V90). Idempotent: a database provisioned from SQLite V90 or later already has
-- the table. Removal goes with the profile in the services.
CREATE TABLE IF NOT EXISTS personal_access_tokens (
    id VARCHAR(191) NOT NULL PRIMARY KEY,
    user_id VARCHAR(191) NOT NULL,
    name VARCHAR(80) NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    token_hint VARCHAR(8) NOT NULL,
    scopes VARCHAR(200) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    last_used_at DATETIME(6) NULL,
    revoked_at DATETIME(6) NULL,
    UNIQUE KEY uk_personal_access_tokens_hash (token_hash),
    INDEX idx_personal_access_tokens_user (user_id, revoked_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
