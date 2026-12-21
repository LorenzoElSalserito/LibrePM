-- The widgets a person keeps on their dashboard (SQLite V87). Idempotent: a database provisioned from SQLite V87 or
-- later already has the table. Removal goes with the profile in the services.
CREATE TABLE IF NOT EXISTS dashboard_layouts (
    user_id VARCHAR(191) NOT NULL PRIMARY KEY,
    widgets LONGTEXT NOT NULL,
    updated_at DATETIME(6) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
