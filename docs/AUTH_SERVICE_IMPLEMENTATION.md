# CodePulse — Auth Service Implementation (Phase 2)

## 1. Scope & Architecture

`auth-service` (port `8081`) owns user identity, credentials, role assignment (`STUDENT`, `MENTOR`), asymmetric RSA JWT issuance, refresh token lifecycle, email verification, and password reset. It stores data exclusively in MySQL (`codepulse_auth`) managed by Flyway (`V1__init_auth_schema.sql`).

### Package Structure (`com.codepulse.auth`)
- `authentication/controller/` — `AuthController` (`/api/auth/*`)
- `authentication/service/` — `AuthenticationService`
- `authentication/dto/` — `RegisterRequest`, `LoginRequest`, `RegisterResponse`, `AuthResponse`, `UserResponse`, `VerifyEmailRequest`, `ResendVerificationRequest`, `ForgotPasswordRequest`, `ResetPasswordRequest`, `MessageResponse`
- `user/entity/` — `User`, `UserRole`, `AccountStatus`
- `user/repository/` — `UserRepository`
- `user/service/` — `UserService`
- `token/` — `RefreshToken`, `RefreshTokenRepository`, `RefreshTokenService`, `TokenHashUtil`
- `verification/` — `EmailVerificationToken`, `EmailVerificationTokenRepository`, `PasswordResetToken`, `PasswordResetTokenRepository`, `VerificationMailService`, `VerificationService`, `PasswordResetService`
- `security/` — `RsaKeyProvider`, `JwtService`, `RateLimiterService`, `CsrfProtectionFilter`, `RestAuthenticationEntryPoint`, `RestAccessDeniedHandler`
- `config/` — `AuthProperties`, `ClockConfig`, `SecurityConfig`, `DevAccountSeeder`
- `exception/` — `ApiErrorResponse`, `GlobalExceptionHandler`, custom domain exceptions

---

## 2. Authentication & Token Lifecycles

### Asymmetric RSA JWT Lifecycle
- **Signing algorithm:** `RS256` via Spring Security's `NimbusJwtEncoder` (no custom cryptography).
- **Validation:** `NimbusJwtDecoder.withPublicKey(...)` with `JwtTimestampValidator`, `JwtIssuerValidator`, and `JwtClaimValidator` for `aud`.
- **Claims:**
  - `sub`: immutable user UUID
  - `role`: `STUDENT` or `MENTOR` (mapped to `ROLE_STUDENT` / `ROLE_MENTOR`)
  - `iss`: `codepulse-auth` (`JWT_ISSUER`)
  - `aud`: `codepulse-api` (`JWT_AUDIENCE`)
  - `jti`: random UUID per token
  - `iat` / `exp`: UTC timestamps, default expiry `PT15M` (`JWT_ACCESS_TOKEN_EXPIRATION`)
- **Key management:**
  - Production requires both `JWT_PRIVATE_KEY_PATH` (PKCS#8 PEM) and `JWT_PUBLIC_KEY_PATH` (X.509 PEM). Missing paths fail startup fast.
  - Ephemeral in-memory keypair generation is strictly disabled by default and enabled only in `application-dev.yml` and `application-test.yml`.
- **Phase 3 distribution strategy:** Mount **only** the public key (`JWT_PUBLIC_KEY_PATH`) into `core-service`; never share the private key, database credentials, or JPA entities.

### Refresh Token Lifecycle & Concurrency Protection
- **Generation:** 32 bytes from `SecureRandom`, Base64URL-encoded without padding.
- **Storage:** Only SHA-256 hex hashes (`CHAR(64)`) are persisted in `refresh_tokens`.
- **Cookie:** `cp_refresh_token` (`HttpOnly=true`, `SameSite=Lax`, `Path=/api/auth`, `Secure=true` outside dev profile, default `P7D`).
- **Rotation:** `RefreshTokenService.rotate(...)` acquires a database `PESSIMISTIC_WRITE` lock and executes an atomic conditional `UPDATE ... SET revoked_at = :now WHERE id = :id AND revoked_at IS NULL AND expires_at > :now`. Concurrent requests presenting the same token cannot both succeed.
- **Revocation:** Revoked on logout and on password reset (`revokeAllActiveByUserId`).

### Logout & Stateless Access Token Caveat
- `POST /api/auth/logout` requires a valid Bearer JWT and CSRF check (when the refresh cookie is present), revokes the refresh token in MySQL, and clears `cp_refresh_token` and `XSRF-TOKEN` cookies.
- Already-issued access tokens remain valid until `exp` (up to 15 minutes) unless an explicit revocation/denylist store is introduced later.

---

## 3. Security Decisions

- **Public registration:** `RegisterRequest` intentionally omits any `role` field, and `UserService.createStudent` hardcodes `UserRole.STUDENT`. Any client-supplied `role` field in JSON is ignored and cannot grant `MENTOR`.
- **Password hashing:** `BCryptPasswordEncoder`; hashes are never returned or logged. Login runs a dummy BCrypt check when an email is not found to reduce timing leaks.
- **Email normalization:** Request DTO compact constructors trim and lowercase emails before Bean Validation and persistence.
- **Unverified account login policy:** Newly registered accounts start with `email_verified = false` and `account_status = PENDING_VERIFICATION`. By default (`REQUIRE_VERIFIED_EMAIL_FOR_LOGIN=false`), unverified users can sign in with `emailVerified: false` so the frontend can display verification status and resend options, while `SUSPENDED` / `DISABLED` accounts are always blocked (`403`). Set `REQUIRE_VERIFIED_EMAIL_FOR_LOGIN=true` to require verified email before login.
- **CSRF protection:** `auth-service` issues a readable `XSRF-TOKEN` cookie alongside `cp_refresh_token`. `CsrfProtectionFilter` checks `Origin`/`Referer` allowlisting and constant-time double-submit `X-XSRF-TOKEN` header matching on `POST /api/auth/refresh` and `POST /api/auth/logout`.
- **Account enumeration protection:** `login` returns `"Invalid email or password"` for both missing emails and wrong passwords; `resend-verification` and `forgot-password` return identical generic `200 OK` messages regardless of whether an account exists.
- **Rate limiting:** In-memory sliding window (`AUTH_RATE_LIMIT_MAX_REQUESTS`, `AUTH_RATE_LIMIT_WINDOW`) applied to `/verify-email`, `/resend-verification`, `/forgot-password`, and `/reset-password` returning `429 Too Many Requests`.
- **Security headers:** `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy: no-referrer`, `Cache-Control: no-store`, and `Content-Security-Policy: default-src 'none'; frame-ancestors 'none'`.
- **Dev account seeding:** `DevAccountSeeder` activates only when `SPRING_PROFILES_ACTIVE=dev` AND `DEV_SEED_ENABLED=true`. Passwords must come from `DEV_STUDENT_PASSWORD` / `DEV_MENTOR_PASSWORD` (no hardcoded defaults). Creation is idempotent.

---

## 4. Generating Local RSA Keys (PowerShell + OpenSSL)

```powershell
# Create an ignored local keys directory (never commit *.pem)
New-Item -ItemType Directory -Force -Path .\local-keys

# Generate 2048-bit RSA private key (PKCS#8)
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out .\local-keys\jwt-private.pem

# Extract matching X.509 public key (share only this with core-service in Phase 3)
openssl rsa -pubout -in .\local-keys\jwt-private.pem -out .\local-keys\jwt-public.pem
```

Set in your local `.env`:
```env
JWT_PRIVATE_KEY_PATH=C:/Users/dhari/OneDrive/Desktop/CodePulse/local-keys/jwt-private.pem
JWT_PUBLIC_KEY_PATH=C:/Users/dhari/OneDrive/Desktop/CodePulse/local-keys/jwt-public.pem
```

---

## 5. Local Startup

1. Ensure MySQL 8 is running on port `3306` with `codepulse_auth` credentials configured in environment variables.
2. Optionally run Mailpit locally on SMTP port `1025` with `AUTH_MAIL_ENABLED=true`.
3. Start `auth-service` with the `dev` profile:
   ```powershell
   cd auth-service
   $env:SPRING_PROFILES_ACTIVE = "dev"
   $env:AUTH_DB_USERNAME = "root"
   $env:AUTH_DB_PASSWORD = "<your-password>"
   .\mvnw.cmd spring-boot:run
   ```
4. Verify health: `http://localhost:8081/actuator/health`
