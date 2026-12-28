# CodePulse — Phase 5 Verification Report

## 1. Automated Verification Summary

| Component | Command | Result |
| :--- | :--- | :--- |
| **`auth-service`** | `cd auth-service; .\mvnw.cmd -B test` | **BUILD SUCCESS** — `Tests run: 18, Failures: 0, Errors: 0, Skipped: 0` (1m 11s) |
| **`core-service`** | `cd core-service; .\mvnw.cmd -B test` | **BUILD SUCCESS** — `Tests run: 20, Failures: 0, Errors: 0, Skipped: 0` (1m 54s) |
| **`frontend`** | `npm test --prefix frontend; npm run build --prefix frontend` | **PASS** — `5 test files, 10 tests passed`, Vite production build succeeded (`dist/`) |

### Phase 5 Test Coverage
- **`ExternalIntegrationsTest` (6 tests):**
  - LeetCode daily challenge JSON parsing & normalization (`METADATA_ONLY`).
  - Invalid LeetCode responses & unsafe URLs rejected (`leetcode.com.evil.example`, `javascript:`, `http://`).
  - LeetCode public profile stats parsing (`total`, `easy`, `medium`, `hard`, missing profile -> `null`, no fabricated calendar).
  - GFG HTML metadata parsing (`difficulty`, non-greedy complexity regex `O(N)` / `O(1)`, canonical URL) + Jsoup XSS sanitization (strips `<script>`, `<iframe>`, `onclick`, `javascript:`; preserves safe HTTPS links with `noopener noreferrer`).
  - `ExternalCallExecutor`: retries `500`, `429` (`Retry-After`), and timeout (`ResourceAccessException`); never retries `403`.
  - `InMemoryTtlCache`: deduplicates concurrent in-flight loads into a single upstream call.
- **`DailyQuestionAndVerificationIntegrationTest` (2 tests):**
  - Independent platform failure isolation (LeetCode `UNAVAILABLE` while GFG succeeds) + idempotent persistence on `(platform, question_date)`.
  - Authenticated student username verification (`FOUND`), `UNAVAILABLE` never overwrites existing `FOUND`, stats endpoint returns normalized counts, unauthenticated access rejected (`401`).
- **`DailyChallenges.test.jsx` (2 tests):** Separate LeetCode & GFG cards with official `Solve Problem` links, partial platform failure + retry flow.

---

## 2. Live Feasibility & Environment Verification (Reported Separately)
- **Live read-only PoC (2026-12-28):**
  - `POST https://leetcode.com/graphql` (`activeDailyCodingChallengeQuestion` & `matchedUser`) returned `200 OK` with verified metadata schema.
  - `GET https://www.geeksforgeeks.org/problem-of-the-day` returned `200 OK`.
- **RSA keypair generated (gitignored):** `local-keys/jwt-private.pem` (1704 B, PKCS#8) and `local-keys/jwt-public.pem` (451 B, X.509).
- **Live DB migrations & cross-process E2E pending:** `.env` has not been created yet (`AUTH_DB_PASSWORD`, `CORE_DB_PASSWORD`, and `INTERNAL_SERVICE_KEY` are unset). Automated backend tests executed against isolated H2 in-memory databases (MySQL/PostgreSQL compatibility modes), **not** live MySQL/PostgreSQL instances. See [LOCAL_ENVIRONMENT_SETUP.md](LOCAL_ENVIRONMENT_SETUP.md).

---

## 3. Content Redistribution Policy
Both platforms lack official public APIs and restrict redistribution of full copyrighted problem statements and editorials. Phase 5 defaults to **`METADATA_ONLY` / `SUMMARY_AND_LINK`** mode with validated official `Solve Problem` links. Raw external HTML is never rendered in React.

---

## 4. Phase 6 Prerequisites
1. Populate local `.env` with MySQL/PostgreSQL credentials & `INTERNAL_SERVICE_KEY`, verify live Flyway `V1`–`V4` migrations.
2. Start local Mailpit (SMTP `1025` / Web UI `8025`) for testing separate Thymeleaf HTML emails (`leetcode-daily.html` and `gfg-daily.html`).
3. Confirm `LEETCODE_INTEGRATION_ENABLED=true` / `GFG_INTEGRATION_ENABLED=true` when enabling scheduled fetching.
