-- Outbound webhooks (SQLite V91). Idempotent: a database provisioned from SQLite V91 or later already has the
-- tables. Removal goes with the profile in the services.
CREATE TABLE IF NOT EXISTS webhook_endpoints (
    id VARCHAR(191) NOT NULL PRIMARY KEY,
    owner_user_id VARCHAR(191) NOT NULL,
    name VARCHAR(80) NOT NULL,
    url VARCHAR(500) NOT NULL,
    secret TEXT NOT NULL,
    events VARCHAR(300) NOT NULL,
    allow_private_network BOOLEAN NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    INDEX idx_webhook_endpoints_owner (owner_user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS webhook_deliveries (
    id VARCHAR(191) NOT NULL PRIMARY KEY,
    endpoint_id VARCHAR(191) NOT NULL,
    event_key VARCHAR(191) NOT NULL,
    type VARCHAR(64) NOT NULL,
    payload LONGTEXT NOT NULL,
    attempts INT NOT NULL DEFAULT 0,
    next_attempt_at DATETIME(6) NOT NULL,
    delivered_at DATETIME(6) NULL,
    last_status INT NULL,
    last_error VARCHAR(200) NULL,
    created_at DATETIME(6) NOT NULL,
    UNIQUE KEY uk_webhook_deliveries_key (endpoint_id, event_key),
    INDEX idx_webhook_deliveries_due (delivered_at, next_attempt_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
