# CodePulse — Microservices Design

CodePulse consists of **exactly two** independently runnable Spring Boot microservices. Neither service accesses the other's database, shares JPA entities, or creates cross-database foreign keys.

---

## 1. `auth-service` (Port `8081`)

### Ownership
- User identity (`id`, `name`, `email`).
- Passwords (BCrypt hashes) and account statuses.
- Role assignment (`STUDENT`, `MENTOR`).
- Email verification tokens & password reset tokens.
- Refresh token lifecycle and revocation.
- Asymmetric RSA JWT signing (owns private key).
- Manual mentor provisioning mechanism.

### Package Structure (`com.codepulse.auth`)
- `authentication/` — Registration, login, logout, token refresh controllers & services.
- `security/` — Spring Security filter chain, RSA key loader, JWT issuer, internal service key filter.
- `user/` — User entity, repository, DTOs, `/api/auth/me`, internal mentor lookup endpoint.
- `token/` — Refresh token entity, hashing, rotation, revocation service.
- `verification/` — Email verification & password reset token services + Auth Mail sender.
- `config/` — CORS, properties, OpenAPI/health, Clock (`Asia/Kolkata` / UTC).
- `exception/` — Global `@RestControllerAdvice`, standardized error payloads.

### Key Design Decisions
- **Stable ID:** UUID v4 string (`CHAR(36)` in MySQL) returned as JWT `sub` claim and referenced logically by Core Service.
- **Public Registration Guard:** `POST /api/auth/register` always assigns role `STUDENT` and rejects/ignores any client-supplied role field.
- **Manual Mentor Provisioning:** CLI/profile-guarded seed or admin-only startup script using environment variables (never an open public endpoint).
- **Token Security:** Only SHA-256 hashes of refresh, verification, and password-reset tokens are persisted.
- **Health Endpoint:** `GET /actuator/health` (with DB indicator).

### Local Environment Variables
- `AUTH_PORT` (default `8081`)
- `AUTH_DB_URL`, `AUTH_DB_USERNAME`, `AUTH_DB_PASSWORD`
- `JWT_PRIVATE_KEY_PATH` / `JWT_PRIVATE_KEY_PEM`, `JWT_PUBLIC_KEY_PATH` / `JWT_PUBLIC_KEY_PEM`
- `JWT_ISSUER`, `JWT_AUDIENCE`, `JWT_ACCESS_EXPIRY_MINUTES`, `JWT_REFRESH_EXPIRY_DAYS`
- `INTERNAL_SERVICE_KEY`
- `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `AUTH_MAIL_ENABLED`
- `FRONTEND_URL`, `CORS_ALLOWED_ORIGINS`

---

## 2. `core-service` (Port `8082`)

### Ownership
- Student profiles (`leetcode_username`, email subscription preferences, sync metadata).
- Mentorship relationships and state transitions.
- Daily coding questions (LeetCode & GeeksforGeeks).
- Performance snapshots and available submission history.
- Weekly & monthly report computation (on-demand from stored data).
- Separate HTML email rendering (`leetcode-daily.html`, `gfg-daily.html`) and delivery logs.
- Unsubscribe token records.
- Scheduled background jobs (`Asia/Kolkata`).

### Package Structure (`com.codepulse.core`)
- `student/` — Student profile init/get/update, subscription settings, unsubscribe endpoint.
- `mentor/` — Mentor overview, assigned student list, mentor report access endpoints.
- `mentorship/` — Request, cancel, accept, reject, revoke workflows + transactional guards.
- `analytics/` — Performance sync orchestration, snapshot storage, weekly/monthly report calculator.
- `integration/auth/` — `RestClient` adapter for internal mentor lookup (`X-Internal-Service-Key`).
- `integration/leetcode/` — GraphQL client, rate limiting, retry/backoff, caching, DTO mapping.
- `integration/geeksforgeeks/` — Permitted metadata/POTD client, HTML sanitization (Jsoup), caching.
- `question/` — Daily question storage, date verification, `/api/questions/daily`.
- `email/` — Thymeleaf templates, Jsoup sanitizer, Mail sender, retry handler, `email_logs`.
- `scheduler/` — Configurable cron jobs (`Asia/Kolkata`), toggleable via properties in dev.
- `security/` — Resource-server style JWT validation (RSA public key only), role & ownership checks.
- `config/` — `RestClient` timeouts, CORS, scheduler config, properties.
- `exception/` — Global `@RestControllerAdvice`, standardized error payloads.

### Key Design Decisions
- **Resource-Level Authorization:** Every student endpoint verifies `student_profile.user_id == jwt.sub`. Every mentor report endpoint verifies an active `ACCEPTED` row exists in `mentor_students` linking `jwt.sub` (`mentor_user_id`) and the target `student_id`.
- **Single Fetch, Fan-Out Send:** Each platform's daily question is fetched **once** per day, persisted to `daily_questions`, and reused for all eligible subscribed students.
- **No Distributed Transactions:** SMTP delivery uses idempotent lookup + unique `(student_id, question_id)` constraint in `email_logs`. Remaining risk of duplicate send if SMTP succeeds before DB commit is explicitly documented.
- **Health Endpoint:** `GET /actuator/health` (with DB indicator).

### Local Environment Variables
- `CORE_PORT` (default `8082`)
- `CORE_DB_URL`, `CORE_DB_USERNAME`, `CORE_DB_PASSWORD`
- `JWT_PUBLIC_KEY_PATH` / `JWT_PUBLIC_KEY_PEM`, `JWT_ISSUER`, `JWT_AUDIENCE`
- `AUTH_SERVICE_BASE_URL`, `INTERNAL_SERVICE_KEY`
- `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `CORE_MAIL_ENABLED`
- `SCHEDULER_ENABLED`, `SCHEDULER_TIMEZONE` (`Asia/Kolkata`)
- `LEETCODE_GRAPHQL_URL`, `GFG_POTD_URL`, `INTEGRATION_MOCK_ENABLED`
- `FRONTEND_URL`, `CORS_ALLOWED_ORIGINS`

---

## 3. Shared Cross-Cutting Standards

| Concern | Standard |
| :--- | :--- |
| Build tool | Independent `pom.xml` + Maven Wrapper (`mvnw` / `mvnw.cmd`) per service |
| Database migrations | Independent Flyway `src/main/resources/db/migration/V1__*.sql` |
| Logging | Structured SLF4J logback pattern with timestamp, level, service, correlation/request ID |
| Error format | `{ "timestamp", "status", "error", "message", "path", "fieldErrors" }` |
| Containerization | Multi-stage independent `Dockerfile` per service (non-root user) |
| Testing | JUnit 5 + Mockito + Spring Boot Test per service (independent test suite) |
