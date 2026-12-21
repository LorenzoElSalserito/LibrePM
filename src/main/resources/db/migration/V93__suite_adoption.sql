-- Adoption with the other app of the suite: a reference of the other app can be linked to a project or a profile of
-- LibrePM, by a choice of the user in "Complete the data". Its proposals belong to the profile that ran the adoption.
ALTER TABLE suite_links ADD COLUMN local_type VARCHAR(16);
ALTER TABLE suite_links ADD COLUMN local_id VARCHAR(64);
ALTER TABLE suite_links ADD COLUMN linked_by VARCHAR(36);
ALTER TABLE suite_links ADD COLUMN linked_at TIMESTAMP;
CREATE INDEX idx_suite_links_local ON suite_links(local_type, local_id);

ALTER TABLE data_review_items ADD COLUMN owner_user_id VARCHAR(36);
CREATE INDEX idx_data_review_items_owner ON data_review_items(owner_user_id, status);
