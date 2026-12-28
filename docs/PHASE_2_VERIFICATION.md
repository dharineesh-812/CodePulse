# CodePulse — Phase 2 Verification Report

## 1. Automated Verification Summary

| Component | Command | Result |
| :--- | :--- | :--- |
| **`auth-service`** | `cd auth-service; .\mvnw.cmd -B test` | **BUILD SUCCESS** — `Tests run: 15, Failures: 0, Errors: 0, Skipped: 0` (14.376s) |
| **`core-service`** | `cd core-service; .\mvnw.cmd -B test` | **BUILD SUCCESS** — `Tests run: 1, Failures: 0, Errors: 0, Skipped: 0` (2.931s) |
| **`frontend`** | `npm test --prefix frontend; npm run build --prefix frontend` | **PASS** — `1 passed (1)`, Vite production build succeeded (`dist/`) |
| **Ports** | `5173, 8081, 8082, 3306, 5432` | All FREE at inspection time |

### Auth Service Test Breakdown
- `AuthControllerIntegrationTest` (8 tests):
  - Successful student registration (normalized email, BCrypt hash verified in DB, hash omitted from response, verification token stored hashed)
  - Duplicate email registration (`409`) & prevention of unauthorized `MENTOR` role assignment
  - Invalid registration data (`400` with field errors)
  - Full login -> `/api/auth/me` -> CSRF failure checks -> refresh rotation -> revoked token reuse rejection -> unauthenticated logout rejection -> authenticated logout clearing cookie -> logged-out refresh rejection
  - Generic login failure messages (unknown email vs wrong password) & disabled account rejection (`403`)
  - Email verification (expired token rejected, valid token activates account, token reuse rejected)
  - Password reset (anti-enumeration response match, password hash update, all refresh tokens revoked, old password fails, new password succeeds)
  - Role-based access restriction (`ROLE_STUDENT` forbidden on `@PreAuthorize("hasRole('MENTOR')")`, `ROLE_MENTOR` allowed)
- `JwtServiceTest` (4 tests): valid claim inspection (`sub`, `role`, `iss=codepulse-auth`, `aud=codepulse-api`, `jti`, `iat`, `exp`), expired token rejection, wrong RSA signature rejection, wrong issuer/audience rejection.
- `RefreshTokenConcurrencyTest` (1 test): 2 concurrent threads rotating the same refresh token -> exactly 1 succeeds, 1 fails, exactly 1 active replacement token remains.
- `RateLimiterServiceTest` (1 test): sliding-window rate limiter enforces request limit.
- `AuthServiceApplicationTests` (1 test): package sanity test.

---

## 2. Manual Testing Commands (PowerShell)

Start `auth-service` in `dev` profile (with MySQL running on port `3306`):
```powershell
cd auth-service
$env:SPRING_PROFILES_ACTIVE = "dev"
$env:AUTH_DB_USERNAME = "root"
$env:AUTH_DB_PASSWORD = "<your-password>"
.\mvnw.cmd spring-boot:run
```

Then run the manual smoke flow in a second PowerShell window:
```powershell
# 1. Health check
Invoke-RestMethod http://localhost:8081/actuator/health

# 2. Register a student (role field ignored if supplied)
$reg = @{ name = "Alice Student"; email = "alice@example.com"; password = "SecurePassword123!" } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri http://localhost:8081/api/auth/register -ContentType "application/json" -Body $reg

# 3. Login and capture cookies + session
$login = @{ email = "alice@example.com"; password = "SecurePassword123!" } | ConvertTo-Json
$res = Invoke-RestMethod -Method Post -Uri http://localhost:8081/api/auth/login -ContentType "application/json" -Body $login -SessionVariable sess
$token = $res.accessToken
$xsrf = ($sess.Cookies.GetCookies("http://localhost:8081") | Where-Object { $_.Name -eq "XSRF-TOKEN" }).Value

# 4. Call /api/auth/me with Bearer JWT
Invoke-RestMethod -Method Get -Uri http://localhost:8081/api/auth/me -Headers @{ Authorization = "Bearer $token" }

# 5. Rotate refresh token (requires cookie session + X-XSRF-TOKEN header)
$rotated = Invoke-RestMethod -Method Post -Uri http://localhost:8081/api/auth/refresh -WebSession $sess -Headers @{ Origin = "http://localhost:5173"; "X-XSRF-TOKEN" = $xsrf }
$newToken = $rotated.accessToken
$newXsrf = ($sess.Cookies.GetCookies("http://localhost:8081") | Where-Object { $_.Name -eq "XSRF-TOKEN" }).Value

# 6. Logout
Invoke-RestMethod -Method Post -Uri http://localhost:8081/api/auth/logout -WebSession $sess -Headers @{ Authorization = "Bearer $newToken"; Origin = "http://localhost:5173"; "X-XSRF-TOKEN" = $newXsrf }
```

---

## 3. Known Limitations & Blockers
- **Live MySQL / PostgreSQL runtime checks pending:** Both database services were stopped (ports `3306` and `5432` free) during verification. Automated tests ran cleanly against isolated in-memory H2 in MySQL compatibility mode (`flyway.enabled=false`). Flyway execution against live MySQL 8 should be verified once MySQL is started locally.
- **In-memory rate limiter:** Suitable for a single-instance MVP; multi-instance horizontal scaling would need shared state (outside MVP scope).
- **Stateless access tokens:** Existing access JWTs remain valid up to 15 minutes after logout/password reset until `exp`.
- **Internal mentor lookup endpoint:** Deferred to Phase 3/4 alongside Core Service integration, keeping Phase 2 strictly scoped to Auth Service.
- **Mail delivery:** Disabled by default (`AUTH_MAIL_ENABLED=false`) and mocked in tests via `RecordingMailSender`.
