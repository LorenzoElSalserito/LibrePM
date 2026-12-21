-- Outbound webhooks of a profile: events of the projects the profile reads, signed with HMAC-SHA256. The secret is
-- sealed with the installation key; deliveries wait in a queue with retries, like the suite outbox.
CREATE TABLE webhook_endpoints (
    id TEXT PRIMARY KEY,
    owner_user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name VARCHAR(80) NOT NULL,
    url VARCHAR(500) NOT NULL,
    secret TEXT NOT NULL,
    events VARCHAR(300) NOT NULL,
    allow_private_network BOOLEAN NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL
);
CREATE INDEX idx_webhook_endpoints_owner ON webhook_endpoints(owner_user_id);

CREATE TABLE webhook_deliveries (
    id TEXT PRIMARY KEY,
    endpoint_id TEXT NOT NULL REFERENCES webhook_endpoints(id) ON DELETE CASCADE,
    event_key VARCHAR(191) NOT NULL,
    type VARCHAR(64) NOT NULL,
    payload TEXT NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMP NOT NULL,
    delivered_at TIMESTAMP,
    last_status INTEGER,
    last_error VARCHAR(200),
    created_at TIMESTAMP NOT NULL,
    UNIQUE (endpoint_id, event_key)
);
CREATE INDEX idx_webhook_deliveries_due ON webhook_deliveries(delivered_at, next_attempt_at);
