-- Suite channel with AssociaGo on the same computer. A peer is the other app once paired: the token it presents is
-- kept as a SHA-256 hash, the token LibrePM presents to it is sealed with the installation key. The profile that
-- paired decides what the peer reads: only the projects that profile can read.
CREATE TABLE suite_peers (
    id TEXT PRIMARY KEY,
    app VARCHAR(32) NOT NULL,
    label VARCHAR(200),
    base_url VARCHAR(255) NOT NULL,
    inbound_token_hash VARCHAR(64) NOT NULL,
    outbound_token TEXT NOT NULL,
    owner_user_id TEXT NOT NULL,
    paired_at TIMESTAMP NOT NULL,
    revoked_at TIMESTAMP
);
CREATE INDEX idx_suite_peers_app ON suite_peers(app, revoked_at);
CREATE INDEX idx_suite_peers_token ON suite_peers(inbound_token_hash);

-- Pairing codes shown to the other app: stored as SHA-256, valid five minutes, used once.
CREATE TABLE suite_pairing_codes (
    id TEXT PRIMARY KEY,
    code_hash VARCHAR(64) NOT NULL,
    created_by TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    used_at TIMESTAMP,
    cancelled_at TIMESTAMP
);
CREATE INDEX idx_suite_pairing_codes_hash ON suite_pairing_codes(code_hash);

-- Wrong codes, to lock pairing after five in five minutes.
CREATE TABLE suite_pairing_failures (
    id TEXT PRIMARY KEY,
    failed_at TIMESTAMP NOT NULL
);

-- Events received, once each: a repeated event key has no effect.
CREATE TABLE suite_inbox (
    event_key VARCHAR(191) PRIMARY KEY,
    app VARCHAR(32) NOT NULL,
    type VARCHAR(64) NOT NULL,
    payload TEXT,
    outcome VARCHAR(16) NOT NULL,
    received_at TIMESTAMP NOT NULL
);

-- Events to deliver to the peer, retried from one minute up to six hours; after ten attempts Settings › Suite shows them as not delivered.
CREATE TABLE suite_outbox (
    id TEXT PRIMARY KEY,
    peer_id TEXT NOT NULL REFERENCES suite_peers(id) ON DELETE CASCADE,
    event_key VARCHAR(191) NOT NULL,
    type VARCHAR(64) NOT NULL,
    payload TEXT NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMP NOT NULL,
    delivered_at TIMESTAMP,
    last_error TEXT,
    created_at TIMESTAMP NOT NULL,
    UNIQUE (peer_id, event_key)
);
CREATE INDEX idx_suite_outbox_due ON suite_outbox(delivered_at, next_attempt_at);

-- References of the other app received with its events: read-only, kept after the pairing is revoked.
CREATE TABLE suite_links (
    id TEXT PRIMARY KEY,
    app VARCHAR(32) NOT NULL,
    ref_type VARCHAR(64) NOT NULL,
    ref_id VARCHAR(191) NOT NULL,
    code VARCHAR(191),
    label VARCHAR(500),
    state VARCHAR(64),
    url VARCHAR(500),
    updated_at TIMESTAMP NOT NULL,
    UNIQUE (app, ref_type, ref_id)
);
