-- Local API for other programs on this computer (off until a profile turns it on in Settings). A personal token acts
-- for the profile that created it, within its scopes, until it expires or is revoked; only its SHA-256 is kept.
CREATE TABLE personal_access_tokens (
    id TEXT PRIMARY KEY,
    user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name VARCHAR(80) NOT NULL,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    token_hint VARCHAR(8) NOT NULL,
    scopes VARCHAR(200) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    last_used_at TIMESTAMP,
    revoked_at TIMESTAMP
);
CREATE INDEX idx_personal_access_tokens_user ON personal_access_tokens(user_id, revoked_at);
