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
| `expires_at` | `TIMESTAMP` | NOT NULL | Expiry UTC |
| `revoked_at` | `TIMESTAMP` | NULL | Populated on logout/rotation |
| `created_at` | `TIMESTAMP` | NOT NULL | UTC |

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
| `user_id` | `VARCHAR(36)` | NOT NULL, UNIQUE | Logical ref to Auth `users.id` |
| `student_name` | `VARCHAR(120)` | NOT NULL | Cached display name from registration/JWT sync |
| `student_email` | `VARCHAR(255)` | NOT NULL | Cached email for email delivery |
| `leetcode_username` | `VARCHAR(100)` | NOT NULL | Platform handle |
| `email_verified` | `BOOLEAN` | NOT NULL DEFAULT FALSE | Synced/refreshed verification gate |
| `leetcode_email_enabled` | `BOOLEAN` | NOT NULL DEFAULT TRUE | Subscription toggle |
| `gfg_email_enabled` | `BOOLEAN` | NOT NULL DEFAULT TRUE | Subscription toggle |
| `last_synced_at` | `TIMESTAMPTZ` | NULL | Last successful LeetCode sync |
| `created_at` | `TIMESTAMPTZ` | NOT NULL | Registration/init time |
| `updated_at` | `TIMESTAMPTZ` | NOT NULL | Updated time |

### `mentor_students`
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | PK | Relationship ID |
| `student_id` | `UUID` | NOT NULL, FK -> `student_profiles(id)` | ON DELETE CASCADE |
| `mentor_user_id` | `VARCHAR(36)` | NOT NULL | Logical ref to Auth `users.id` |
| `mentor_name` | `VARCHAR(120)` | NOT NULL | Cached display name |
| `mentor_email` | `VARCHAR(255)` | NOT NULL | Cached mentor email |
| `status` | `VARCHAR(20)` | NOT NULL | `PENDING`, `ACCEPTED`, `REJECTED`, `REVOKED` |
| `requested_at` | `TIMESTAMPTZ` | NOT NULL | Creation time |
| `responded_at` | `TIMESTAMPTZ` | NULL | Accept/reject timestamp |
| `ended_at` | `TIMESTAMPTZ` | NULL | Cancel/revoke timestamp |

**Concurrency-safe PostgreSQL partial unique indexes:**
- `CREATE UNIQUE INDEX ux_mentor_students_one_active ON mentor_students (student_id) WHERE status = 'ACCEPTED';`
- `CREATE UNIQUE INDEX ux_mentor_students_one_pending ON mentor_students (student_id) WHERE status = 'PENDING';`

### `daily_questions`
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | PK | Question ID |
| `platform` | `VARCHAR(20)` | NOT NULL | `LEETCODE` or `GEEKSFORGEEKS` |
| `external_id` | `VARCHAR(100)` | NULL | Platform slug/ID |
| `title` | `VARCHAR(255)` | NOT NULL | Problem title |
| `difficulty` | `VARCHAR(30)` | NOT NULL | `EASY`, `MEDIUM`, `HARD`, etc. |
| `problem_html` | `TEXT` | NULL | Sanitized HTML (only permitted content / summary) |
| `content_mode` | `VARCHAR(30)` | NOT NULL DEFAULT 'SUMMARY_AND_LINK' | `FULL_SANITIZED` or `SUMMARY_AND_LINK` |
| `problem_url` | `VARCHAR(500)` | NOT NULL | Original official URL |
| `question_date` | `DATE` | NOT NULL | Platform date (`Asia/Kolkata`) |
| `fetched_at` | `TIMESTAMPTZ` | NOT NULL | Retrieval timestamp |

Unique constraint: `UNIQUE (platform, question_date)`.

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
| `delivery_status` | `VARCHAR(20)` | NOT NULL | `PENDING`, `SENT`, `FAILED`, `SKIPPED` |
| `retry_count` | `INT` | NOT NULL DEFAULT 0 | Retry attempts |
| `sent_at` | `TIMESTAMPTZ` | NULL | Sent timestamp |
| `last_attempt_at` | `TIMESTAMPTZ` | NULL | Last try timestamp |
| `error_message` | `TEXT` | NULL | Truncated failure reason |

Unique constraint: `UNIQUE (student_id, question_id)`.

### `unsubscribe_tokens`
| Column | Type | Constraints | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | PK | Record ID |
| `student_id` | `UUID` | NOT NULL, FK -> `student_profiles(id)` | ON DELETE CASCADE |
| `platform` | `VARCHAR(20)` | NOT NULL | `LEETCODE` or `GEEKSFORGEEKS` |
| `token_hash` | `CHAR(64)` | NOT NULL, UNIQUE | SHA-256 hex hash |
| `created_at` | `TIMESTAMPTZ` | NOT NULL | Created timestamp |
| `used_at` | `TIMESTAMPTZ` | NULL | Nullable (re-clickable or single-use) |
