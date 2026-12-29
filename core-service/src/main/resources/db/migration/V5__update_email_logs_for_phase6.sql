-- Phase 6B: Extend email_logs for state machine, retries, and processing recovery.
-- Preserves V1–V4 untouched. Existing UNIQUE (student_id, question_id) from V1 remains active.

ALTER TABLE email_logs
    DROP CONSTRAINT chk_email_logs_status;

ALTER TABLE email_logs
    ADD CONSTRAINT chk_email_logs_status
        CHECK (delivery_status IN ('PENDING', 'PROCESSING', 'SENT', 'FAILED', 'SKIPPED', 'UNKNOWN'));

ALTER TABLE email_logs
    ADD COLUMN platform VARCHAR(20) NOT NULL DEFAULT 'LEETCODE',
    ADD COLUMN attempt_count INT NOT NULL DEFAULT 0,
    ADD COLUMN next_retry_at TIMESTAMPTZ NULL,
    ADD COLUMN processing_started_at TIMESTAMPTZ NULL,
    ADD COLUMN last_error_code VARCHAR(60) NULL,
    ADD COLUMN created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP;

ALTER TABLE email_logs
    ADD CONSTRAINT chk_email_logs_platform
        CHECK (platform IN ('LEETCODE', 'GEEKSFORGEEKS'));

CREATE INDEX idx_email_logs_status_retry ON email_logs (delivery_status, next_retry_at);
