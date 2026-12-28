# CodePulse — Local Environment Setup (Windows 11 + PowerShell)

## 1. Current Local Status (Verified 2026-12-28)

| Item | Status | Notes |
| :--- | :--- | :--- |
| **`local-keys/jwt-private.pem`** | Generated (1704 B, PKCS#8 RSA-2048) | Ignored by `.gitignore` (`*.pem`). Mount ONLY in `auth-service`. |
| **`local-keys/jwt-public.pem`** | Generated (451 B, X.509 RSA-2048) | Ignored by `.gitignore` (`*.pem`). Mount in both `auth-service` and `core-service`. |
| **`MySQL80`** | Running (`3306`, PID `6164`) | Required database: `codepulse_auth`. |
| **`postgresql-x64-15` & `postgresql-x64-19`** | Both Running (`5432` held by PID `35020`) | Required database: `codepulse_core`. Verify which instance owns `5432` in Services/pgAdmin before creating DB if needed. |
| **`.env`** | **Not created yet** | Copy from `.env.example` and enter your real local DB passwords & generated `INTERNAL_SERVICE_KEY`. |
| **App Ports (`5173, 8081, 8082`)** | Free | No conflicts. |

---

## 2. Create `.env` & Generate `INTERNAL_SERVICE_KEY`

Spring Boot does **not** automatically read `.env` files. Populate `.env` for reference and load variables into your PowerShell session before starting each service.

```powershell
# 1. Copy example template (never commit .env)
Copy-Item .env.example .env

# 2. Generate a cryptographically secure random INTERNAL_SERVICE_KEY (do not print/commit)
$bytes = New-Object byte[] 32
[System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
$internalKey = [Convert]::ToBase64String($bytes)
Write-Host "Generated INTERNAL_SERVICE_KEY in memory (length: $($internalKey.Length))"
```

Edit `.env` locally with your real MySQL and PostgreSQL credentials:
- `AUTH_DB_USERNAME` / `AUTH_DB_PASSWORD`
- `CORE_DB_USERNAME` / `CORE_DB_PASSWORD`
- `INTERNAL_SERVICE_KEY`
- `JWT_PRIVATE_KEY_PATH=C:/Users/dhari/OneDrive/Desktop/CodePulse/local-keys/jwt-private.pem`
- `JWT_PUBLIC_KEY_PATH=C:/Users/dhari/OneDrive/Desktop/CodePulse/local-keys/jwt-public.pem`

---

## 3. Load `.env` into PowerShell & Start Services

```powershell
# Helper to load key=value lines from .env into the current PowerShell process only
Get-Content .env | ForEach-Object {
    if ($_ -match '^\s*#' -or $_ -match '^\s*$') { return }
    $parts = $_ -split '=', 2
    if ($parts.Length -eq 2) {
        [Environment]::SetEnvironmentVariable($parts[0].Trim(), $parts[1].Trim(), 'Process')
    }
}

# Start auth-service (Window 1)
cd auth-service
$env:SPRING_PROFILES_ACTIVE = "dev"
.\mvnw.cmd spring-boot:run

# Start core-service (Window 2 — load .env first, omit private key path!)
cd core-service
Remove-Item Env:JWT_PRIVATE_KEY_PATH -ErrorAction SilentlyContinue
.\mvnw.cmd spring-boot:run

# Start frontend (Window 3)
cd frontend
npm run dev
```

Verify health endpoints:
- `http://localhost:8081/actuator/health`
- `http://localhost:8082/actuator/health`
- `http://localhost:5173`

---

## 4. Safety Checks

Verify no secret files are tracked by Git:
```powershell
git check-ignore -v .env local-keys/jwt-private.pem local-keys/jwt-public.pem
git status --short
```
