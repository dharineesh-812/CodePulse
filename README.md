# CodePulse

**Automated Coding Challenge Delivery and Student Performance Monitoring System** for college placement training.

## Architecture

- **`frontend/`** — React (ES6+ / JSX), Vite, Tailwind CSS, React Router DOM, Axios, Recharts, Lucide React, Vitest (Port `5173`)
- **`auth-service/`** — Spring Boot, MySQL (`codepulse_auth`), Flyway, RSA JWT issuer (Port `8081`)
- **`core-service/`** — Spring Boot, PostgreSQL (`codepulse_core`), Flyway, integrations, Thymeleaf HTML emails, scheduler, analytics (Port `8082`)
- **`docs/`** — Architecture, database, API contracts, feasibility, implementation plan, and progress tracker.

## Development Status

- **Phase 0:** Completed — architecture, database, API, and integration feasibility docs.
- **Phase 1:** Foundation scaffold — repository layout, React frontend base, Auth Service & Core Service foundations, Flyway migrations, Dockerfiles, and health endpoints.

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
