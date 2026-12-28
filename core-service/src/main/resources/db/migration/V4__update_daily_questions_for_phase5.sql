-- Phase 5: Extend daily_questions and student_profiles verification metadata.
-- Preserves V1, V2, and V3 untouched.

ALTER TABLE daily_questions
    ADD COLUMN slug VARCHAR(255) NULL,
    ADD COLUMN examples TEXT NULL,
    ADD COLUMN constraints TEXT NULL,
    ADD COLUMN expected_time_complexity VARCHAR(100) NULL,
    ADD COLUMN expected_auxiliary_space_complexity VARCHAR(100) NULL,
    ADD COLUMN original_difficulty VARCHAR(50) NULL,
    ADD COLUMN content_availability VARCHAR(30) NOT NULL DEFAULT 'METADATA_ONLY',
    ADD COLUMN source_timezone VARCHAR(40) NOT NULL DEFAULT 'UTC',
    ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP;

ALTER TABLE daily_questions
    ADD CONSTRAINT chk_daily_questions_difficulty
        CHECK (difficulty IN ('EASY', 'MEDIUM', 'HARD', 'UNKNOWN'));

CREATE INDEX idx_daily_questions_question_date ON daily_questions (question_date);
CREATE INDEX idx_daily_questions_platform ON daily_questions (platform);

ALTER TABLE student_profiles
    ADD COLUMN leetcode_verified_at TIMESTAMPTZ NULL,
    ADD COLUMN leetcode_verification_status VARCHAR(30) NOT NULL DEFAULT 'UNVERIFIED';

ALTER TABLE student_profiles
    ADD CONSTRAINT chk_student_profiles_lc_verification_status
        CHECK (leetcode_verification_status IN ('UNVERIFIED', 'FOUND', 'NOT_FOUND', 'UNAVAILABLE'));
