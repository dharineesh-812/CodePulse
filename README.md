# CodePulse

**Automated Coding Challenge Delivery and Student Performance Monitoring System** for college placement training.

## Architecture

- **`frontend/`** — React (ES6+ / JSX), Vite, Tailwind CSS, React Router DOM, Axios, Recharts, Lucide React, Vitest (Port `5173`)
- **`auth-service/`** — Spring Boot, MySQL (`codepulse_auth`), Flyway, RSA JWT issuer (Port `8081`)
- **`core-service/`** — Spring Boot, PostgreSQL (`codepulse_core`), Flyway, integrations, Thymeleaf HTML emails, scheduler, analytics (Port `8082`)
- **`docs/`** — Architecture, database, API contracts, feasibility, implementation plan, and progress tracker.

## Development Status

- **Phase 0:** Completed — architecture, database, API, and integration feasibility docs.
- **Phase 1:** Completed — repository layout, React frontend base, Auth Service & Core Service foundations, Flyway migrations, Dockerfiles, and health endpoints.
- **Phase 2:** Completed — `auth-service` authentication, BCrypt password hashing, asymmetric RS256 JWTs, refresh token rotation with concurrency protection, CSRF double-submit cookies, email verification, password reset, rate limiting, and optional dev-only seeding. See [AUTH_SERVICE_IMPLEMENTATION.md](docs/AUTH_SERVICE_IMPLEMENTATION.md) and [PHASE_2_VERIFICATION.md](docs/PHASE_2_VERIFICATION.md).
- **Phase 3:** Completed — `core-service` RS256 public-key JWT validation, narrow internal identity API + `AuthServiceClient`, `V2` student profile migration, idempotent student profile CRUD + email subscription preferences, and React JS auth/onboarding integration. See [PHASE_3_VERIFICATION.md](docs/PHASE_3_VERIFICATION.md).
- **Phase 4:** Completed — mentor selection by registered email, `V3` mentorship migration (`CANCELLED` state, optimistic locking, history index), `MentorshipAuthorizationService`, student & mentor APIs, concurrency protection, rate limiting, and `MyMentor` / `StudentRequests` / `MyStudents` pages. See [MENTORSHIP_IMPLEMENTATION.md](docs/MENTORSHIP_IMPLEMENTATION.md) and [PHASE_4_VERIFICATION.md](docs/PHASE_4_VERIFICATION.md).
- **Phase 5:** Completed — LeetCode GraphQL & GeeksforGeeks POTD integrations (default `METADATA_ONLY` / `SUMMARY_AND_LINK`), Jsoup HTML sanitization, URL allowlisting, TTL cache + request deduplication, `V4` migration, daily challenge APIs, public LeetCode profile verification/stats, and `DailyChallenges` page. See [LEETCODE_INTEGRATION.md](docs/LEETCODE_INTEGRATION.md), [GFG_INTEGRATION.md](docs/GFG_INTEGRATION.md), and [PHASE_5_VERIFICATION.md](docs/PHASE_5_VERIFICATION.md).
- **Phase 6:** Completed (uncommitted, awaiting approval) — SaaS design system with light/dark/system themes, collapsible student & mentor layouts, split-screen auth, redesigned landing page, `V5` email log state machine, separate Thymeleaf HTML + plain-text daily challenge emails, `Asia/Kolkata` scheduler (disabled by default in dev/test), RFC 8058 + scanner-safe platform-specific unsubscribe flow. See [FRONTEND_DESIGN_SYSTEM.md](docs/FRONTEND_DESIGN_SYSTEM.md), [FRONTEND_REFINEMENT_REPORT.md](docs/FRONTEND_REFINEMENT_REPORT.md), [EMAIL_AUTOMATION.md](docs/EMAIL_AUTOMATION.md), [EMAIL_TEMPLATE_DESIGN.md](docs/EMAIL_TEMPLATE_DESIGN.md), and [PHASE_6_VERIFICATION.md](docs/PHASE_6_VERIFICATION.md).

## Quick Setup (Phase 1)

1. Copy `.env.example` to `.env` and fill in your local MySQL/PostgreSQL credentials.
2. Frontend:
   ```powershell
   cd frontend
   npm install
   npm run dev
   ```
3. Backend services (requires JDK 21+ and MySQL 8 / PostgreSQL running locally):
   - Auth Service: `cd auth-service && .\mvnw.cmd spring-boot:run`
   - Core Service: `cd core-service && .\mvnw.cmd spring-boot:run`
   - Health checks:
     - `http://localhost:8081/actuator/health`
     - `http://localhost:8082/actuator/health`
