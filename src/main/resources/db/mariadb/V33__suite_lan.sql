-- Suite channel on the local network: the SHA-256 fingerprint of the other app's certificate, pinned at pairing, and
-- when a call met a different certificate (the pairing must then be made again).
ALTER TABLE suite_peers ADD COLUMN IF NOT EXISTS cert_fingerprint VARCHAR(64);
ALTER TABLE suite_peers ADD COLUMN IF NOT EXISTS cert_changed_at DATETIME(6);
