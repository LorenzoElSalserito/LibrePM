-- Local-network pairings record which certificate of this computer they were made with, so that «Regenerate» on one
-- computer revokes only its own pairings when several computers share one MariaDB database.
ALTER TABLE suite_peers ADD COLUMN IF NOT EXISTS local_cert_fingerprint VARCHAR(64);
