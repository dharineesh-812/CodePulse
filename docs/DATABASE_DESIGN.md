# CodePulse — Database Design

Each microservice owns its own database engine, schema, and Flyway migrations. There are **no cross-database foreign keys**. Identity references across services use the Auth Service `users.id` (`UUID` string, `CHAR(36)` / `VARCHAR(36)`).

---

## 1. Auth Service Database — MySQL 8 (`codepulse_auth`, Port `3306`)

### `users`
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `CHAR(36)` | PK | UUID v4 string (JWT `sub`) |
| `name` | `VARCHAR(120)` | NOT NULL | Full name |
| `email` | `VARCHAR(255)` | NOT NULL, UNIQUE | Lowercased normalized email |
| `password_hash` | `VARCHAR(255)` | NOT NULL | BCrypt hash |
| `role` | `VARCHAR(20)` | NOT NULL | `STUDENT` or `MENTOR` |
| `email_verified` | `BOOLEAN` | NOT NULL DEFAULT FALSE | Must be true before emails / mentoring |
| `account_status` | `VARCHAR(30)` | NOT NULL DEFAULT 'PENDING_VERIFICATION' | `PENDING_VERIFICATION`, `ACTIVE`, `SUSPENDED`, `DISABLED` |
| `created_at` | `TIMESTAMP` | NOT NULL | UTC |
| `updated_at` | `TIMESTAMP` | NOT NULL | UTC |

Indexes: `ux_users_email`, `idx_users_role_status`.

### `refresh_tokens`
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `CHAR(36)` | PK | UUID v4 |
| `user_id` | `CHAR(36)` | NOT NULL, FK -> `users(id)` | ON DELETE CASCADE |
| `token_hash` | `CHAR(64)` | NOT NULL, UNIQUE | SHA-256 hex hash |
| `expires_at` | `TIMESTAMP` | NOT NULL | Expiry UTC (default 7 days) |
| `revoked_at` | `TIMESTAMP` | NULL | Populated atomically on logout/rotation/password reset |
| `created_at` | `TIMESTAMP` | NOT NULL | UTC |

*No schema changes were required beyond `V1__init_auth_schema.sql` in Phase 2.* Concurrent refresh rotation safety uses `PESSIMISTIC_WRITE` row locking combined with a conditional `UPDATE ... WHERE revoked_at IS NULL AND expires_at > :now`.

Indexes: `idx_refresh_tokens_user_id`, `ux_refresh_tokens_hash`.

### `email_verification_tokens`
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `CHAR(36)` | PK | UUID v4 |
| `user_id` | `CHAR(36)` | NOT NULL, FK -> `users(id)` | ON DELETE CASCADE |
| `token_hash` | `CHAR(64)` | NOT NULL, UNIQUE | SHA-256 hex hash |
| `expires_at` | `TIMESTAMP` | NOT NULL | UTC (e.g., 24h) |
| `used_at` | `TIMESTAMP` | NULL | Single-use marker |
| `created_at` | `TIMESTAMP` | NOT NULL | UTC |

### `password_reset_tokens`
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `CHAR(36)` | PK | UUID v4 |
| `user_id` | `CHAR(36)` | NOT NULL, FK -> `users(id)` | ON DELETE CASCADE |
| `token_hash` | `CHAR(64)` | NOT NULL, UNIQUE | SHA-256 hex hash |
| `expires_at` | `TIMESTAMP` | NOT NULL | UTC (e.g., 1h) |
| `used_at` | `TIMESTAMP` | NULL | Single-use marker |
| `created_at` | `TIMESTAMP` | NOT NULL | UTC |

---

## 2. Core Service Database — PostgreSQL (`codepulse_core`, Port `5432`)

### `student_profiles`
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | PK | Local profile ID |
| `user_id` | `VARCHAR(36)` | NOT NULL, UNIQUE | Logical ref to Auth `users.id` (extracted strictly from JWT `sub`) |
| `student_name` | `VARCHAR(120)` | NULL *(V2)* | Cached display name fetched from `auth-service` |
| `student_email` | `VARCHAR(255)` | NULL *(V2)* | Cached email fetched from `auth-service` |
| `leetcode_username` | `VARCHAR(100)` | NOT NULL | Indexed (`idx_student_profiles_leetcode_username`) |
| `leetcode_username_verified` | `BOOLEAN` | NOT NULL DEFAULT FALSE *(V2)* | External verification deferred to Phase 5 |
| `email_verified` | `BOOLEAN` | NOT NULL DEFAULT FALSE | Refreshed from `auth-service` |
| `leetcode_email_enabled` | `BOOLEAN` | NOT NULL DEFAULT FALSE *(V2)* | Disabled until explicit verified opt-in |
| `gfg_email_enabled` | `BOOLEAN` | NOT NULL DEFAULT FALSE *(V2)* | Disabled until explicit verified opt-in |
| `onboarding_completed` | `BOOLEAN` | NOT NULL DEFAULT FALSE *(V2)* | Set `true` after `POST /api/student/profile` |
| `last_synced_at` | `TIMESTAMPTZ` | NULL | Last successful LeetCode sync |
| `created_at` | `TIMESTAMPTZ` | NOT NULL | UTC |
| `updated_at` | `TIMESTAMPTZ` | NOT NULL | UTC |

*Added via `V2__update_student_profiles_for_phase3.sql` without modifying `V1__init_core_schema.sql`.*
**Future analytics strategy for username changes:** Changing `leetcode_username` resets `leetcode_username_verified = false` without deleting historical snapshots in Phase 3. In Phase 7, snapshots/submissions will be tagged or segmented by LeetCode username handle so statistics from different accounts are never merged.

### `mentor_students`
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | PK | Relationship ID |
| `student_id` | `UUID` | NOT NULL, FK -> `student_profiles(id)` | ON DELETE CASCADE |
| `mentor_user_id` | `VARCHAR(36)` | NOT NULL | Logical ref to Auth `users.id` |
| `mentor_name` | `VARCHAR(120)` | NOT NULL | Cached display name |
| `mentor_email` | `VARCHAR(255)` | NOT NULL | Cached mentor email |
| `status` | `VARCHAR(20)` | NOT NULL | `PENDING`, `ACCEPTED`, `REJECTED`, `CANCELLED`, `REVOKED` *(V3)* |
| `requested_at` | `TIMESTAMPTZ` | NOT NULL | Creation time (UTC) |
| `responded_at` | `TIMESTAMPTZ` | NULL | Accept/reject timestamp (UTC) |
| `ended_at` | `TIMESTAMPTZ` | NULL | Cancel/revoke timestamp (UTC) |
| `updated_at` | `TIMESTAMPTZ` | NOT NULL *(V3)* | Last mutation time (UTC) |
| `version` | `BIGINT` | NOT NULL DEFAULT 0 *(V3)* | JPA `@Version` optimistic lock |

**Indexes & concurrency-safe PostgreSQL partial unique indexes:**
- `CREATE UNIQUE INDEX ux_mentor_students_one_active ON mentor_students (student_id) WHERE status = 'ACCEPTED';` *(V1)*
- `CREATE UNIQUE INDEX ux_mentor_students_one_pending ON mentor_students (student_id) WHERE status = 'PENDING';` *(V1)*
- `CREATE INDEX idx_mentor_students_mentor_status ON mentor_students (mentor_user_id, status);` *(V1)*
- `CREATE INDEX idx_mentor_students_student_requested ON mentor_students (student_id, requested_at DESC);` *(V3)*

### `daily_questions`
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | PK | Question ID |
| `platform` | `VARCHAR(20)` | NOT NULL | `LEETCODE` or `GEEKSFORGEEKS` |
| `external_id` | `VARCHAR(100)` | NULL | Platform ID |
| `title` | `VARCHAR(255)` | NOT NULL | Problem title |
| `slug` | `VARCHAR(255)` | NULL *(V4)* | Platform slug |
| `difficulty` | `VARCHAR(30)` | NOT NULL | `EASY`, `MEDIUM`, `HARD`, `UNKNOWN` *(CHECK in V4)* |
| `original_difficulty` | `VARCHAR(50)` | NULL *(V4)* | Raw platform difficulty label |
| `problem_html` | `TEXT` | NULL | Sanitized permitted HTML/summary only |
| `examples` | `TEXT` | NULL *(V4)* | Nullable examples field |
| `constraints` | `TEXT` | NULL *(V4)* | Nullable constraints field |
| `expected_time_complexity` | `VARCHAR(100)` | NULL *(V4)* | Nullable GFG/platform complexity |
| `expected_auxiliary_space_complexity` | `VARCHAR(100)` | NULL *(V4)* | Nullable GFG/platform complexity |
| `content_mode` | `VARCHAR(30)` | NOT NULL | Legacy sync field |
| `content_availability` | `VARCHAR(30)` | NOT NULL DEFAULT 'METADATA_ONLY' *(V4)* | `FULL_SANITIZED`, `SUMMARY_AND_LINK`, `METADATA_ONLY`, `UNAVAILABLE` |
| `problem_url` | `VARCHAR(500)` | NOT NULL | Validated HTTPS official URL |
| `question_date` | `DATE` | NOT NULL | Source challenge date (`UTC` / `Asia/Kolkata`) |
| `source_timezone` | `VARCHAR(40)` | NOT NULL DEFAULT 'UTC' *(V4)* | Platform date timezone |
| `fetched_at` | `TIMESTAMPTZ` | NOT NULL | Initial retrieval UTC |
| `updated_at` | `TIMESTAMPTZ` | NOT NULL *(V4)* | Last update UTC |

Unique constraint: `UNIQUE (platform, question_date)`. Indexes: `idx_daily_questions_question_date`, `idx_daily_questions_platform` *(V4)*.
*`V4__update_daily_questions_for_phase5.sql` also adds `leetcode_verified_at` and `leetcode_verification_status` (`UNVERIFIED`, `FOUND`, `NOT_FOUND`, `UNAVAILABLE`) to `student_profiles`.*

### `performance_snapshots`
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | PK | Snapshot ID |
| `student_id` | `UUID` | NOT NULL, FK -> `student_profiles(id)` | ON DELETE CASCADE |
| `snapshot_date` | `DATE` | NOT NULL | Snapshot date (`Asia/Kolkata`) |
| `easy_solved` | `INT` | NOT NULL DEFAULT 0 | Lifetime Easy solved |
| `medium_solved` | `INT` | NOT NULL DEFAULT 0 | Lifetime Medium solved |
| `hard_solved` | `INT` | NOT NULL DEFAULT 0 | Lifetime Hard solved |
| `total_solved` | `INT` | NOT NULL DEFAULT 0 | Lifetime total solved |
| `topic_stats_json` | `JSONB` | NULL | Topic-wise counts where available |
| `data_source` | `VARCHAR(30)` | NOT NULL DEFAULT 'LEETCODE_PUBLIC' | Source tag |
| `synced_at` | `TIMESTAMPTZ` | NOT NULL | Exact sync timestamp |

Unique constraint: `UNIQUE (student_id, snapshot_date)`.

### `submissions`
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | PK | Record ID |
| `student_id` | `UUID` | NOT NULL, FK -> `student_profiles(id)` | ON DELETE CASCADE |
| `external_submission_id` | `VARCHAR(100)` | NOT NULL | Platform ID / composite key |
| `problem_slug` | `VARCHAR(255)` | NOT NULL | Slug |
| `problem_title` | `VARCHAR(255)` | NULL | Title |
| `difficulty` | `VARCHAR(30)` | NULL | `EASY`, `MEDIUM`, `HARD` |
| `submitted_at` | `TIMESTAMPTZ` | NOT NULL | Submission timestamp |
| `status` | `VARCHAR(40)` | NOT NULL | e.g., `Accepted` |

Unique constraint: `UNIQUE (student_id, external_submission_id)`.

### `email_logs`
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | PK | Log ID |
| `student_id` | `UUID` | NOT NULL, FK -> `student_profiles(id)` | ON DELETE CASCADE |
| `question_id` | `UUID` | NOT NULL, FK -> `daily_questions(id)` | ON DELETE RESTRICT |
| `platform` | `VARCHAR(20)` | NOT NULL *(V5)* | `LEETCODE` or `GEEKSFORGEEKS` |
| `delivery_status` | `VARCHAR(20)` | NOT NULL | `PENDING`, `PROCESSING`, `SENT`, `FAILED`, `SKIPPED`, `UNKNOWN` *(V5)* |
| `retry_count` | `INT` | NOT NULL DEFAULT 0 | Retry counter |
| `attempt_count` | `INT` | NOT NULL DEFAULT 0 *(V5)* | Total attempts |
| `next_retry_at` | `TIMESTAMPTZ` | NULL *(V5)* | Backoff schedule UTC |
| `processing_started_at` | `TIMESTAMPTZ` | NULL *(V5)* | Claim timestamp UTC |
| `sent_at` | `TIMESTAMPTZ` | NULL | Sent timestamp UTC |
| `last_attempt_at` | `TIMESTAMPTZ` | NULL | Last attempt UTC |
| `last_error_code` | `VARCHAR(60)` | NULL *(V5)* | Machine error code |
| `error_message` | `TEXT` | NULL | Truncated safe reason (no credentials/PII) |
| `created_at` | `TIMESTAMPTZ` | NOT NULL *(V5)* | UTC |
| `updated_at` | `TIMESTAMPTZ` | NOT NULL *(V5)* | UTC |

Unique constraint: `UNIQUE (student_id, question_id)`. Index: `idx_email_logs_status_retry (delivery_status, next_retry_at)` *(V5)*.

### `unsubscribe_tokens`
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | PK | Record ID |
| `student_id` | `UUID` | NOT NULL, FK -> `student_profiles(id)` | ON DELETE CASCADE |
| `platform` | `VARCHAR(20)` | NOT NULL | `LEETCODE` or `GEEKSFORGEEKS` |
| `token_hash` | `CHAR(64)` | NOT NULL, UNIQUE | SHA-256 hex hash |
| `created_at` | `TIMESTAMPTZ` | NOT NULL | Created timestamp |
| `used_at` | `TIMESTAMPTZ` | NULL | Nullable (re-clickable or single-use) |
