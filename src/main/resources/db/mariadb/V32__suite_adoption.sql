-- Adoption with the other app of the suite (SQLite V93). Idempotent: a database provisioned from SQLite V93 or later
-- already has the columns.
ALTER TABLE suite_links ADD COLUMN IF NOT EXISTS local_type VARCHAR(16) NULL;
ALTER TABLE suite_links ADD COLUMN IF NOT EXISTS local_id VARCHAR(64) NULL;
ALTER TABLE suite_links ADD COLUMN IF NOT EXISTS linked_by VARCHAR(191) NULL;
ALTER TABLE suite_links ADD COLUMN IF NOT EXISTS linked_at DATETIME(6) NULL;
CREATE INDEX IF NOT EXISTS idx_suite_links_local ON suite_links(local_type, local_id);

ALTER TABLE data_review_items ADD COLUMN IF NOT EXISTS owner_user_id VARCHAR(191) NULL;
CREATE INDEX IF NOT EXISTS idx_data_review_items_owner ON data_review_items(owner_user_id, status);
