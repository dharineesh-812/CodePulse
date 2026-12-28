# CodePulse — Phase 3 Verification Report

## 1. Automated Verification Summary

| Component | Command | Result |
| :--- | :--- | :--- |
| **`auth-service`** | `cd auth-service; .\mvnw.cmd -B test` | **BUILD SUCCESS** — `Tests run: 18, Failures: 0, Errors: 0, Skipped: 0` (1m 02s) |
| **`core-service`** | `cd core-service; .\mvnw.cmd -B test` | **BUILD SUCCESS** — `Tests run: 7, Failures: 0, Errors: 0, Skipped: 0` (13.135s) |
| **`frontend`** | `npm test --prefix frontend; npm run build --prefix frontend` | **PASS** — `2 passed (2)`, Vite production build succeeded (`dist/`) |

### New Phase 3 Test Coverage
- **`auth-service` (`InternalUserControllerTest`, 3 tests):**
  - Rejects missing key, wrong key, and user JWT on `/internal/users/**` (`401`).
  - Returns safe identity projection without `passwordHash` or tokens.
  - `POST /internal/users/mentor-lookup` returns only `MENTOR` accounts (`404` for `STUDENT`).
- **`core-service` (`StudentProfileIntegrationTest`, 3 tests):**
  - Rejects missing, expired, wrong-RSA-key, wrong-issuer, wrong-audience, missing-`sub`, and invalid-role JWTs (`401`), plus `MENTOR` role on `/api/student/**` (`403`).
  - Verifies `GET /api/student/profile` returns `404` with `code: "PROFILE_NOT_FOUND"` before onboarding, `POST` creates profile (`201`) with `leetcodeUsernameVerified: false`, equivalent repeat is idempotent (`200`), and incompatible duplicate returns `409 Conflict`.
  - Blocks client-supplied `userId` (`400`), maps upstream Auth Service outage to `503` (`UPSTREAM_UNAVAILABLE`), blocks unverified email subscription opt-in (`400`), supports partial `PATCH` preserving omitted fields, allows independent LeetCode/GFG opt-in once verified, and blocks disabled accounts (`403`).
- **`core-service` (`AuthServiceClientTest`, 3 tests):**
  - Retries safe `GET /internal/users/{userId}` on transient `5xx` with `X-Internal-Service-Key`.
  - Returns `Optional.empty()` on `404` without retry.
  - Does not retry `POST /internal/users/mentor-lookup` on `5xx`.
- **`frontend` (`authRefresh.test.js`, `App.test.jsx`, 2 tests):**
  - Verifies `coordinateRefresh()` deduplicates concurrent refresh calls into a single HTTP request.
  - Verifies landing page renders cleanly with session-restore error handling.

---

## 2. Database Migration
- **Preserved untouched:** `core-service/src/main/resources/db/migration/V1__init_core_schema.sql`
- **Added:** `core-service/src/main/resources/db/migration/V2__update_student_profiles_for_phase3.sql`
  - Adds `onboarding_completed BOOLEAN NOT NULL DEFAULT FALSE`
  - Adds `leetcode_username_verified BOOLEAN NOT NULL DEFAULT FALSE`
  - Changes defaults of `leetcode_email_enabled` and `gfg_email_enabled` to `FALSE`
  - Makes `student_name` and `student_email` nullable (cached snapshot from Auth Service)
  - Adds index `idx_student_profiles_leetcode_username`

---

## 3. Manual End-to-End Verification (PowerShell)

1. Generate RSA keypair once (see [AUTH_SERVICE_IMPLEMENTATION.md](AUTH_SERVICE_IMPLEMENTATION.md)):
   - Give `auth-service` **both** `JWT_PRIVATE_KEY_PATH` and `JWT_PUBLIC_KEY_PATH`.
   - Give `core-service` **only** `JWT_PUBLIC_KEY_PATH` (never the private key).
2. Set the same `INTERNAL_SERVICE_KEY` in both services (never expose to frontend).
3. Start MySQL (`3306`) and PostgreSQL (`5432`).
4. Start services:
   - `auth-service` (`8081`, `SPRING_PROFILES_ACTIVE=dev`)
   - `core-service` (`8082`)
   - `frontend` (`5173`, `npm run dev`)
5. Walk through `/register` -> verify email in MySQL or Mailpit -> `/login` -> `/student/onboarding` (create profile, test independent LeetCode/GFG toggles, refresh page to verify cookie session restoration, logout).

---

## 4. Known Limitations
- **Live MySQL/PostgreSQL Flyway execution pending:** Both DB services were stopped (ports `3306` and `5432` free) during automated verification. Tests ran against isolated H2 in-memory databases (MySQL mode for `auth-service`, PostgreSQL mode for `core-service`, `flyway.enabled=false`).
- **LeetCode username verification deferred:** Newly created/updated usernames are stored with `leetcodeUsernameVerified: false` until Phase 5 external integration.
- **No history deletion on username change:** Changing `leetcode_username` preserves historical tables; Phase 7 will scope/segment snapshots by username handle.
- **Full dashboards & mentorship deferred:** `/mentor/ready` is a minimal verified-role placeholder; mentorship, daily questions, emails, analytics, and full dashboards arrive in Phases 4–9.
- **Phase 2 & Phase 3 changes are uncommitted** in the local working tree.
