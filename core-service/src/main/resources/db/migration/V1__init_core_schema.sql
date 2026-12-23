CREATE TABLE student_profiles (
    id UUID PRIMARY KEY,
    user_id VARCHAR(36) NOT NULL,
    student_name VARCHAR(120) NOT NULL,
    student_email VARCHAR(255) NOT NULL,
    leetcode_username VARCHAR(100) NOT NULL,
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    leetcode_email_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    gfg_email_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    last_synced_at TIMESTAMPTZ NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ux_student_profiles_user_id UNIQUE (user_id)
);

CREATE TABLE mentor_students (
    id UUID PRIMARY KEY,
    student_id UUID NOT NULL,
    mentor_user_id VARCHAR(36) NOT NULL,
    mentor_name VARCHAR(120) NOT NULL,
    mentor_email VARCHAR(255) NOT NULL,
    status VARCHAR(20) NOT NULL,
    requested_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    responded_at TIMESTAMPTZ NULL,
    ended_at TIMESTAMPTZ NULL,
    CONSTRAINT fk_mentor_students_student FOREIGN KEY (student_id) REFERENCES student_profiles (id) ON DELETE CASCADE,
    CONSTRAINT chk_mentor_students_status CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED', 'REVOKED'))
);

CREATE INDEX idx_mentor_students_mentor_status ON mentor_students (mentor_user_id, status);
CREATE UNIQUE INDEX ux_mentor_students_one_active ON mentor_students (student_id) WHERE status = 'ACCEPTED';
CREATE UNIQUE INDEX ux_mentor_students_one_pending ON mentor_students (student_id) WHERE status = 'PENDING';

CREATE TABLE daily_questions (
    id UUID PRIMARY KEY,
    platform VARCHAR(20) NOT NULL,
    external_id VARCHAR(100) NULL,
    title VARCHAR(255) NOT NULL,
    difficulty VARCHAR(30) NOT NULL,
    problem_html TEXT NULL,
    content_mode VARCHAR(30) NOT NULL DEFAULT 'SUMMARY_AND_LINK',
    problem_url VARCHAR(500) NOT NULL,
    question_date DATE NOT NULL,
    fetched_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ux_daily_questions_platform_date UNIQUE (platform, question_date),
    CONSTRAINT chk_daily_questions_platform CHECK (platform IN ('LEETCODE', 'GEEKSFORGEEKS'))
);

CREATE TABLE performance_snapshots (
    id UUID PRIMARY KEY,
    student_id UUID NOT NULL,
    snapshot_date DATE NOT NULL,
    easy_solved INT NOT NULL DEFAULT 0,
    medium_solved INT NOT NULL DEFAULT 0,
    hard_solved INT NOT NULL DEFAULT 0,
    total_solved INT NOT NULL DEFAULT 0,
    topic_stats_json JSONB NULL,
    data_source VARCHAR(30) NOT NULL DEFAULT 'LEETCODE_PUBLIC',
    synced_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_performance_snapshots_student FOREIGN KEY (student_id) REFERENCES student_profiles (id) ON DELETE CASCADE,
    CONSTRAINT ux_performance_snapshots_student_date UNIQUE (student_id, snapshot_date)
);

CREATE TABLE submissions (
    id UUID PRIMARY KEY,
    student_id UUID NOT NULL,
    external_submission_id VARCHAR(100) NOT NULL,
    problem_slug VARCHAR(255) NOT NULL,
    problem_title VARCHAR(255) NULL,
    difficulty VARCHAR(30) NULL,
    submitted_at TIMESTAMPTZ NOT NULL,
    status VARCHAR(40) NOT NULL,
    CONSTRAINT fk_submissions_student FOREIGN KEY (student_id) REFERENCES student_profiles (id) ON DELETE CASCADE,
    CONSTRAINT ux_submissions_student_external UNIQUE (student_id, external_submission_id)
);

CREATE INDEX idx_submissions_student_submitted_at ON submissions (student_id, submitted_at);

CREATE TABLE email_logs (
    id UUID PRIMARY KEY,
    student_id UUID NOT NULL,
    question_id UUID NOT NULL,
    delivery_status VARCHAR(20) NOT NULL,
    retry_count INT NOT NULL DEFAULT 0,
    sent_at TIMESTAMPTZ NULL,
    last_attempt_at TIMESTAMPTZ NULL,
    error_message TEXT NULL,
    CONSTRAINT fk_email_logs_student FOREIGN KEY (student_id) REFERENCES student_profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_email_logs_question FOREIGN KEY (question_id) REFERENCES daily_questions (id) ON DELETE RESTRICT,
    CONSTRAINT ux_email_logs_student_question UNIQUE (student_id, question_id),
    CONSTRAINT chk_email_logs_status CHECK (delivery_status IN ('PENDING', 'SENT', 'FAILED', 'SKIPPED'))
);

CREATE TABLE unsubscribe_tokens (
    id UUID PRIMARY KEY,
    student_id UUID NOT NULL,
    platform VARCHAR(20) NOT NULL,
    token_hash CHAR(64) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    used_at TIMESTAMPTZ NULL,
    CONSTRAINT fk_unsubscribe_tokens_student FOREIGN KEY (student_id) REFERENCES student_profiles (id) ON DELETE CASCADE,
    CONSTRAINT ux_unsubscribe_tokens_hash UNIQUE (token_hash),
    CONSTRAINT chk_unsubscribe_tokens_platform CHECK (platform IN ('LEETCODE', 'GEEKSFORGEEKS'))
);
