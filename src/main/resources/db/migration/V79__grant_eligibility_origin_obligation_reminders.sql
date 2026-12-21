-- Eligibility: a requirement is mandatory unless said otherwise.
ALTER TABLE call_requirements ADD COLUMN mandatory BOOLEAN DEFAULT TRUE;

-- An awarded call: amounts, dates and, for a call that started a project, where it came from.
ALTER TABLE grant_calls ADD COLUMN awarded_amount REAL;
ALTER TABLE grant_calls ADD COLUMN cofinancing_amount REAL;
ALTER TABLE grant_calls ADD COLUMN start_date DATE;
ALTER TABLE grant_calls ADD COLUMN end_date DATE;
ALTER TABLE grant_calls ADD COLUMN origin_app VARCHAR(32);
ALTER TABLE grant_calls ADD COLUMN origin_type VARCHAR(32);
ALTER TABLE grant_calls ADD COLUMN origin_id VARCHAR(191);
ALTER TABLE grant_calls ADD COLUMN origin_code VARCHAR(128);
ALTER TABLE grant_calls ADD COLUMN origin_label VARCHAR(255);
CREATE UNIQUE INDEX ux_grant_calls_origin ON grant_calls(origin_app, origin_type, origin_id);

-- Obligation reminders: how many days ahead, and the deadline already reminded.
ALTER TABLE obligation_records ADD COLUMN remind_days_before INTEGER;
ALTER TABLE obligation_records ADD COLUMN reminded_for DATE;

-- Overdue is worked out from the deadline, no longer stored.
UPDATE obligation_records SET status = 'PENDING' WHERE status = 'OVERDUE';
