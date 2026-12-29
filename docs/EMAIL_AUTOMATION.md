# CodePulse — Automated Daily Email Delivery (Phase 6B)

## 1. Scope
Strictly **two** scheduled student-facing content emails are sent — separately:
1. `CodePulse | LeetCode Daily Challenge | {Date}` (`email/leetcode-daily.html`)
2. `CodePulse | GFG Problem of the Day | {Date}` (`email/gfg-daily.html`)

Never sends weekly/monthly reports, performance summaries, mentorship notices, promotional emails, or solutions/editorials. Auth verification and password reset emails remain separate inside `auth-service`.

## 2. Scheduling (`DailyChallengeScheduler`, Timezone: `Asia/Kolkata`)
Gated by `EMAIL_SCHEDULER_ENABLED=true` (default `false` in dev/test):
- `06:00 AM` (`LEETCODE_FETCH_CRON`) — fetch LeetCode daily challenge.
- `06:00 AM` (`GFG_FETCH_CRON`) — fetch GFG Problem of the Day.
- `07:00 AM` (`LEETCODE_EMAIL_CRON`) — send LeetCode emails (`UTC` date verified).
- `07:00 AM` (`GFG_EMAIL_CRON`) — send GFG emails (`Asia/Kolkata` date verified).
- Every 30 minutes (`EMAIL_RETRY_CRON`) — retry eligible `FAILED` deliveries.

## 3. Delivery Guarantees, State Machine & Concurrency
Statuses in `email_logs` (`V5__update_email_logs_for_phase6.sql`): `PENDING`, `PROCESSING`, `SENT`, `FAILED`, `SKIPPED`, `UNKNOWN`.
- **Unique constraint:** `UNIQUE (student_id, question_id)`.
- **No open DB transaction during SMTP:** `DailyEmailDeliveryService` performs:
  1. Re-check live subscription & `AuthServiceClient.getUserById` eligibility (`ACTIVE`, `emailVerified == true`, `STUDENT`).
  2. Short `@Transactional` claim (`PENDING`/`FAILED` -> `PROCESSING`, `PESSIMISTIC_WRITE`).
  3. SMTP send via bounded worker pool (`EMAIL_WORKER_POOL_SIZE`, default 2) **outside** any transaction.
  4. Short `@Transactional` outcome write (`SENT`, `FAILED`, `SKIPPED`, or `UNKNOWN`).
- **Failure classification:**
  - Transient errors -> `FAILED` with exponential backoff (`EMAIL_RETRY_BACKOFF`, max `EMAIL_MAX_ATTEMPTS`).
  - Permanent errors (`AddressException`, `550`/`551`/`553`) -> `SKIPPED`.
  - Ambiguous `SocketTimeoutException` -> `UNKNOWN` (not blindly retried).
- **Remaining SMTP caveat:** Standard SMTP does not support distributed 2PC with PostgreSQL. If SMTP accepts a message and the subsequent DB `markSent` write crashes, a duplicate delivery is possible (at-least-once trade-off).

## 4. Platform-Specific Unsubscribe
- Opaque `SecureRandom` tokens stored SHA-256 hashed in `unsubscribe_tokens`.
- `GET /api/subscriptions/unsubscribe?token=...` is **read-only** so email link scanners cannot accidentally unsubscribe students.
- `POST /api/subscriptions/unsubscribe` confirms unsubscribe idempotently for **one platform only**.
- Messages include RFC 8058 `List-Unsubscribe` and `List-Unsubscribe-Post: List-Unsubscribe=One-Click` headers.
