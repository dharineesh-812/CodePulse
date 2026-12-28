-- Phase 3 student_profiles alignment without altering previously applied V1 migration.
ALTER TABLE student_profiles
    ADD COLUMN onboarding_completed BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN leetcode_username_verified BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE student_profiles
    ALTER COLUMN leetcode_email_enabled SET DEFAULT FALSE,
    ALTER COLUMN gfg_email_enabled SET DEFAULT FALSE,
    ALTER COLUMN student_name DROP NOT NULL,
    ALTER COLUMN student_email DROP NOT NULL;

CREATE INDEX idx_student_profiles_leetcode_username ON student_profiles (leetcode_username);
