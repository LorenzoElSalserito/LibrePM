-- Suite channel with AssociaGo (SQLite V89). Idempotent: a database provisioned from SQLite V89 or later already has
-- the tables.
CREATE TABLE IF NOT EXISTS suite_peers (
    id VARCHAR(191) NOT NULL PRIMARY KEY,
    app VARCHAR(32) NOT NULL,
    label VARCHAR(200) NULL,
    base_url VARCHAR(255) NOT NULL,
    inbound_token_hash VARCHAR(64) NOT NULL,
    outbound_token TEXT NOT NULL,
    owner_user_id VARCHAR(191) NOT NULL,
    paired_at DATETIME(6) NOT NULL,
    revoked_at DATETIME(6) NULL,
    INDEX idx_suite_peers_app (app, revoked_at),
    INDEX idx_suite_peers_token (inbound_token_hash)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS suite_pairing_codes (
    id VARCHAR(191) NOT NULL PRIMARY KEY,
    code_hash VARCHAR(64) NOT NULL,
    created_by VARCHAR(191) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    used_at DATETIME(6) NULL,
    cancelled_at DATETIME(6) NULL,
    INDEX idx_suite_pairing_codes_hash (code_hash)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS suite_pairing_failures (
    id VARCHAR(191) NOT NULL PRIMARY KEY,
    failed_at DATETIME(6) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS suite_inbox (
    event_key VARCHAR(191) NOT NULL PRIMARY KEY,
    app VARCHAR(32) NOT NULL,
    type VARCHAR(64) NOT NULL,
    payload LONGTEXT NULL,
    outcome VARCHAR(16) NOT NULL,
    received_at DATETIME(6) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS suite_outbox (
    id VARCHAR(191) NOT NULL PRIMARY KEY,
    peer_id VARCHAR(191) NOT NULL,
    event_key VARCHAR(191) NOT NULL,
    type VARCHAR(64) NOT NULL,
    payload LONGTEXT NOT NULL,
    attempts INT NOT NULL DEFAULT 0,
    next_attempt_at DATETIME(6) NOT NULL,
    delivered_at DATETIME(6) NULL,
    last_error TEXT NULL,
    created_at DATETIME(6) NOT NULL,
    UNIQUE KEY uk_suite_outbox_event (peer_id, event_key),
    INDEX idx_suite_outbox_due (delivered_at, next_attempt_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS suite_links (
    id VARCHAR(191) NOT NULL PRIMARY KEY,
    app VARCHAR(32) NOT NULL,
    ref_type VARCHAR(64) NOT NULL,
    ref_id VARCHAR(191) NOT NULL,
    code VARCHAR(191) NULL,
    label VARCHAR(500) NULL,
    state VARCHAR(64) NULL,
    url VARCHAR(500) NULL,
    updated_at DATETIME(6) NOT NULL,
    UNIQUE KEY uk_suite_links_ref (app, ref_type, ref_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
