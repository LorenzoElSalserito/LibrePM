-- The table may already exist after provisioning from an up-to-date SQLite schema.
CREATE TABLE IF NOT EXISTS idempotent_operations (
    id VARCHAR(64) PRIMARY KEY NOT NULL,
    request_hash VARCHAR(64) NOT NULL,
    resource_id VARCHAR(191),
    created_at TIMESTAMP NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
