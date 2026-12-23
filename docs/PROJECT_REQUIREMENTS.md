# CodePulse — Project Requirements

## 1. Overview

**CodePulse** is an *Automated Coding Challenge Delivery and Student Performance Monitoring System* designed for college placement training. It delivers daily LeetCode and GeeksforGeeks (GfG) coding challenge emails separately, tracks students' LeetCode coding performance over time, displays weekly and monthly reports exclusively through dashboards, and enables mentor-student oversight.

**Explicit Non-Goals (MVP):**
- No AI or machine learning features.
- No TypeScript, TSX, Next.js, or Angular.
- No extra microservices, Kafka, RabbitMQ, Redis, Kubernetes, Eureka, or API Gateway.
- No GFG performance analytics (daily question delivery only).
- No weekly/monthly report emails, promotional emails, or mentorship notification emails.
- No solutions or editorials in daily question emails.

---

## 2. Target Users & Roles

Exactly two roles are supported:

| Role | Description | Provisioning |
| :--- | :--- | :--- |
| `STUDENT` | Receives daily challenge emails, tracks LeetCode stats, views own weekly/monthly reports, chooses a mentor. | Public self-registration |
| `MENTOR` | Reviews student requests, accepts/rejects mentorships, monitors assigned students' performance reports. | Secure manual provisioning only (public registration cannot assign `MENTOR`) |

---

## 3. Functional Requirements

### 3.1 Authentication & Identity (`auth-service`)
- Student registration (full name, email, password, LeetCode username, optional mentor email).
- Secure manual mentor provisioning (full name, email, password).
- User login, logout, email verification, password reset / forgot password.
- Short-lived RSA-signed JWT access tokens and securely managed refresh tokens (hashed at rest, delivered via HttpOnly cookie).
- BCrypt password hashing; no plaintext passwords or tokens stored.
- Account status management (`ACTIVE`, `PENDING_VERIFICATION`, `SUSPENDED`, `DISABLED`).
- Narrowly scoped internal service endpoint for Core Service mentor identity lookup.

### 3.2 Student Profile & Mentorship (`core-service`)
- Idempotent authenticated student profile creation/recovery following Auth Service registration.
- Student profile management: LeetCode username, email subscription toggles (`leetcode_email_enabled`, `gfg_email_enabled`).
- Mentor selection via registered mentor email address (either during registration or later from the dashboard).
- Mentorship workflow statuses: `PENDING`, `ACCEPTED`, `REJECTED`, `REVOKED`.
- Rules:
  - One student can have at most one active (`ACCEPTED`) mentor at a time.
  - One mentor can manage multiple students.
  - Duplicate pending requests are prevented.
  - Students can cancel pending requests, remove an active mentor, and request a different mentor.
  - Mentor access to student reports is revoked immediately when mentorship ends.
  - Enforced via database constraints and transactions to guard against concurrency races.
- All mentorship notifications and status updates appear strictly inside the dashboard (no emails).

### 3.3 Daily Coding Question Delivery (`core-service`)
- Fetch LeetCode daily coding challenge once daily (default `06:00 Asia/Kolkata`).
- Fetch GeeksforGeeks Problem of the Day once daily (default `06:00 Asia/Kolkata`).
- Verify platform question dates before delivery.
- Deliver two **separate** HTML emails to verified, subscribed students (default `07:00 Asia/Kolkata`):
  - **LeetCode subject:** `CodePulse | LeetCode Daily Challenge | {Date}`
  - **GeeksforGeeks subject:** `CodePulse | GFG Problem of the Day | {Date}`
- Clean white background, dark readable text, monospace examples, inline CSS, responsive layout, sanitized HTML via Jsoup, rendered with Thymeleaf (`leetcode-daily.html`, `gfg-daily.html`).
- Include direct **Solve Problem** link and safe **Unsubscribe** link.
- Respect content redistribution constraints (see `docs/INTEGRATION_FEASIBILITY.md`).
- Retry failed deliveries every 30 minutes (configurable) with persisted `email_logs`.
- Development profile disables real SMTP and schedulers by default and supports Mailpit.

### 3.4 Performance Tracking & Dashboards (`core-service` + `frontend`)
- Synchronize student LeetCode statistics every 6 hours (configurable) and persist daily `performance_snapshots`.
- Distinguish clearly between:
  - Lifetime solved problems
  - Newly solved unique problems
  - Accepted submissions
- Handle incomplete history, pre-registration dates, and zero denominators without fabricating data.
- Display data coverage and `last_synced_at`.
- **Weekly Report:** newly solved, Easy/Medium/Hard breakdown, daily activity, active days, previous week comparison, growth %, topic-wise practice (where available).
- **Monthly Report:** newly solved, difficulty distribution, weekly breakdown, active days, previous month comparison, growth %, topic-wise practice (where available).
- **Student Dashboard Sidebar:** Overview, Weekly Report, Monthly Report, My Mentor, Settings, Logout.
- **Mentor Dashboard Sidebar:** Overview, My Students, Student Requests, Settings, Logout.

---

## 4. Non-Functional Requirements

| Category | Requirement |
| :--- | :--- |
| **Security** | BCrypt hashing, RSA-256 JWT (issuer, audience, expiry, signature verified), role + resource-level authorization, HttpOnly refresh cookies, CORS/CSRF protection, input validation, environment-based secrets, safe unsubscribe tokens, Jsoup sanitization. |
| **Reliability** | Independent service health endpoints (`/actuator/health`), request timeouts, limited retries with backoff, rate limiting, transactional mentorship rules, graceful degradation when Auth Service is down (Core validates unexpired JWTs locally). |
| **Maintainability** | Clean modular packages, Flyway migrations per service, centralized exception handling, structured logging, unit & integration tests (JUnit, Mockito, Vitest). |
| **Usability** | Developer-oriented neutral UI, dark navy typography, subtle borders, collapsible sidebar, responsive layouts, Recharts visualizations, Lucide icons, loading/empty/error states. |
| **Portability** | Windows 11 + PowerShell friendly scripts, Maven Wrapper (`mvnw.cmd`), Docker & Docker Compose support. |

---

## 5. Technology Stack Summary

- **Frontend:** React, Vite, JavaScript (ES6+), JSX, Tailwind CSS, React Router DOM, Axios, Recharts, Lucide React, Vitest.
- **Backend:** Java 21 target, Spring Boot, Spring Web, Spring Security, JWT (RSA asymmetric), Spring Data JPA, Spring Validation, Spring Boot Mail, Spring Scheduler, Thymeleaf, Jsoup, Spring RestClient, Maven Wrapper, JUnit, Mockito.
- **Databases:** MySQL 8 (`codepulse_auth`), PostgreSQL (`codepulse_core`), Flyway.
- **Deployment & Tooling:** Docker, Docker Compose, Git/GitHub, Mailpit (local email testing).
