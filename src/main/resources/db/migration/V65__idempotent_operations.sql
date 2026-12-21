-- A receipt and its resource are committed atomically. No request body or secret is stored.
CREATE TABLE idempotent_operations (
    id VARCHAR(64) PRIMARY KEY NOT NULL,
    request_hash VARCHAR(64) NOT NULL,
    resource_id VARCHAR(191),
    created_at TIMESTAMP NOT NULL
);
