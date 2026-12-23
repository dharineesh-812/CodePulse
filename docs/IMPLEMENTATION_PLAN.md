# CodePulse — Implementation Plan & Risk Register

## 1. Environment Findings (Phase 0 Verification — 2026-12-23)

| Tool / Resource | Detected Status | Notes / Action Needed |
| :--- | :--- | :--- |
| Workspace | Empty (`c:\Users\dhari\OneDrive\Desktop\CodePulse`) | Ready for Phase 1 |
| Java | OpenJDK `25.0.4.1 LTS` (`C:\Program Files\Microsoft\jdk-25.0.4.101-hotspot\`) | **Java 21 is not installed separately.** Install JDK 21 or configure Maven compiler `<release>21</release>` before Phase 1 |
| Maven | Not installed globally | Use Maven Wrapper (`mvnw.cmd` / `mvnw`) in both services |
| Node.js / npm | Node `v24.16.0`, npm `11.13.0` | Ready |
| Git | `2.49.0.windows.1` | Ready |
| MySQL | `MySQL Server 8.0` installed under `C:\Program Files\MySQL\` | Not on PATH; port `3306` FREE |
| PostgreSQL | `PostgreSQL 19` installed under `C:\Program Files\PostgreSQL\` | Not on PATH; port `5432` FREE |
| Docker | `Docker 29.8.0` installed | Sandbox blocked `~/.docker/config.json` & `compose` plugin lookup; re-verify outside sandbox when starting containers |
| Ports `5173, 8081, 8082, 3306, 5432` | **All FREE** | No port conflicts |

---

## 2. Phased Development Roadmap

| Phase | Scope | Key Deliverables |
| :---: | :--- | :--- |
| **Phase 0** | Environment verification, feasibility & architecture | All 8 `docs/*.md` files *(current)* |
| **Phase 1** | Repository setup & foundations | `frontend/` (Vite+React+JS+Tailwind), `auth-service/` skeleton + Flyway MySQL, `core-service/` skeleton + Flyway PostgreSQL, `.env.example`, `.gitignore`, basic health endpoints |
| **Phase 2** | Auth Service implementation | Registration, login, logout, RSA JWT, refresh cookies, BCrypt, email verification, password reset, manual mentor provisioning, internal mentor lookup, unit tests |
| **Phase 3** | Core Service security & student profiles | RSA public-key JWT validation, Auth Service `RestClient` adapter, idempotent student profile init/get/update, resource ownership checks |
| **Phase 4** | Mentorship workflow | Mentor lookup, request/cancel/accept/reject/revoke, PostgreSQL concurrency partial unique indexes, tests |
| **Phase 5** | LeetCode & GFG integrations | Modular `integration/leetcode` and `integration/geeksforgeeks`, timeouts, retries, caching, dev mock provider |
| **Phase 6** | Separate HTML emails & scheduling | `leetcode-daily.html`, `gfg-daily.html`, Jsoup sanitization, unsubscribe tokens, Spring Scheduler (`Asia/Kolkata`), `email_logs`, Mailpit verification |
| **Phase 7** | Performance sync & analytics | 6-hour sync job, `performance_snapshots`, `submissions`, weekly/monthly report APIs, zero-denominator/incomplete-history handling |
| **Phase 8** | Student dashboard | Overview, Weekly Report, Monthly Report, My Mentor, Settings, Logout, Recharts, Vitest tests |
| **Phase 9** | Mentor dashboard | Overview, My Students (searchable), Individual Student Report, Student Requests, Settings, Logout, Vitest tests |
| **Phase 10** | Integration, security & reliability testing | End-to-end flows, Auth downtime resilience, authorization tests, UI polish |
| **Phase 11** | Docker Compose, scripts & final docs | `docker-compose.yml`, PowerShell start/stop scripts, `README.md`, deployment guide |

---

## 3. Risk Register & Mitigations

| Risk | Likelihood | Impact | Mitigation |
| :--- | :---: | :---: | :--- |
| **JDK 25 vs Java 21 mismatch** | High | Medium | Target Java 21 cleanly in `pom.xml` and recommend installing JDK 21 LTS to match spec and Docker base images (`eclipse-temurin:21-jre`). |
| **Unofficial LeetCode/GFG endpoints blocked or changed** | High | High | Abstract behind integration interfaces, cache daily fetch, rate limit, handle failures gracefully, default to `SUMMARY_AND_LINK`, provide mock profile for dev/tests. |
| **Copyright / ToS violation on full problem scraping** | High | High | Never redistribute full copyrighted text or solutions; link back to official URLs and use `SUMMARY_AND_LINK` unless licensed. |
| **Duplicate email delivery** (SMTP succeeds, DB commit fails) | Low–Med | Medium | Use `UNIQUE (student_id, question_id)` and idempotent checks; explicitly document remaining at-least-once SMTP risk. |
| **Concurrent mentor requests creating 2 active mentors** | Low | High | Enforce PostgreSQL partial unique indexes (`WHERE status = 'ACCEPTED'` and `WHERE status = 'PENDING'`) plus transactional service checks. |
| **Partial registration failure** (Auth succeeds, Core fails) | Medium | Medium | Make `POST /api/student/profile/init` idempotent by `user_id` and retry automatically when the authenticated student enters the app. |
| **Auth Service downtime** | Low | Medium | Core validates unexpired JWTs locally with RSA public key; mentor lookup fails safely with `503`. |
