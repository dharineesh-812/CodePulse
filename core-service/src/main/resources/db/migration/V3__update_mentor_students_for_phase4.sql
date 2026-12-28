-- Phase 4: Extend mentor_students for CANCELLED state, optimistic locking, and history indexing.
-- Preserves V1 and V2 untouched. Partial unique indexes from V1 remain active:
--   ux_mentor_students_one_active  (student_id) WHERE status = 'ACCEPTED'
--   ux_mentor_students_one_pending (student_id) WHERE status = 'PENDING'

ALTER TABLE mentor_students
    DROP CONSTRAINT chk_mentor_students_status;

ALTER TABLE mentor_students
    ADD CONSTRAINT chk_mentor_students_status
        CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED', 'CANCELLED', 'REVOKED'));

ALTER TABLE mentor_students
    ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0;

CREATE INDEX idx_mentor_students_student_requested
    ON mentor_students (student_id, requested_at DESC);
