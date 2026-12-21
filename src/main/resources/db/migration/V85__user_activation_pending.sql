-- Profiles imported as «to be activated»: no credentials, no sign-in, until a future activation enables them.
ALTER TABLE users ADD COLUMN activation_pending BOOLEAN NOT NULL DEFAULT 0;
