# CodePulse — REST API Contracts

All API responses use JSON (`Content-Type: application/json`). Protected endpoints require `Authorization: Bearer <access_jwt>` unless noted otherwise.

## Standard Error Response
```json
{
  "timestamp": "2026-12-23T06:30:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/student/mentor/request",
  "fieldErrors": {
    "mentorEmail": "Must be a valid email address"
  }
}
```

---

## 1. Auth Service (`http://localhost:8081`)

| Method | Endpoint | Auth | Request / Query | Response |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/register` | Public | `{ name, email, password }` | `201 Created` (role forced to `STUDENT`) |
| `POST` | `/api/auth/login` | Public | `{ email, password }` | `200 OK` `{ accessToken, expiresIn, user }` + sets HttpOnly refresh cookie |
| `POST` | `/api/auth/logout` | Cookie / Bearer | — | `204 No Content`, revokes refresh token & clears cookie |
| `POST` | `/api/auth/refresh` | Refresh Cookie | — | `200 OK` `{ accessToken, expiresIn, user }` + rotates refresh cookie |
| `GET` | `/api/auth/me` | Bearer | — | `200 OK` `{ id, name, email, role, emailVerified, accountStatus }` |
| `POST` | `/api/auth/verify-email` | Public | `{ token }` | `200 OK` `{ message }` |
| `POST` | `/api/auth/forgot-password` | Public | `{ email }` | `200 OK` (always generic message to prevent email enumeration) |
| `POST` | `/api/auth/reset-password` | Public | `{ token, newPassword }` | `200 OK` `{ message }` |
| `POST` | `/api/auth/change-password` | Bearer | `{ currentPassword, newPassword }` | `200 OK` `{ message }` |
| `GET` | `/internal/users/mentors/lookup` | `X-Internal-Service-Key` | `?email=` | `200 OK` `{ userId, name, email, role, emailVerified, accountStatus }` |
| `GET` | `/actuator/health` | Public | — | `200 OK` `{ status: "UP" }` |

---

## 2. Core Service (`http://localhost:8082`)

### Student Endpoints (`ROLE_STUDENT`)
| Method | Endpoint | Request / Query | Response |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/student/profile/init` | `{ leetcodeUsername, optional mentorEmail }` | `200/201` idempotent profile init |
| `GET` | `/api/student/profile` | — | `200 OK` profile + subscription flags |
| `PATCH` | `/api/student/profile` | `{ leetcodeUsername?, leetcodeEmailEnabled?, gfgEmailEnabled? }` | `200 OK` updated profile |
| `GET` | `/api/student/stats` | — | `200 OK` lifetime solved, difficulty counts, weekly/monthly solved, streak (nullable), `lastSyncedAt`, data coverage |
| `GET` | `/api/student/reports/weekly` | `?weekStart=YYYY-MM-DD` (optional) | `200 OK` weekly report JSON |
| `GET` | `/api/student/reports/monthly` | `?year=YYYY&month=MM` (optional) | `200 OK` monthly report JSON |
| `POST` | `/api/student/mentor/request` | `{ mentorEmail }` | `201 Created` `PENDING` request |
| `GET` | `/api/student/mentor` | — | `200 OK` active mentor and/or pending request |
| `DELETE` | `/api/student/mentor` | — | `204 No Content` cancels `PENDING` or revokes `ACCEPTED` |

### Mentor Endpoints (`ROLE_MENTOR`)
| Method | Endpoint | Request / Query | Response |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/mentor/overview` | — | `200 OK` assigned count, active count, needing attention, weekly total, period comparisons |
| `GET` | `/api/mentor/requests` | — | `200 OK` list of `PENDING` student requests |
| `PATCH` | `/api/mentor/requests/{id}/accept` | — | `200 OK` updates to `ACCEPTED` |
| `PATCH` | `/api/mentor/requests/{id}/reject` | — | `200 OK` updates to `REJECTED` |
| `GET` | `/api/mentor/students` | `?search=` (optional) | `200 OK` assigned (`ACCEPTED`) students summary |
| `GET` | `/api/mentor/students/{id}/reports/weekly` | `?weekStart=YYYY-MM-DD` | `200 OK` weekly report (403 if not actively assigned) |
| `GET` | `/api/mentor/students/{id}/reports/monthly` | `?year=YYYY&month=MM` | `200 OK` monthly report (403 if not actively assigned) |

### Questions & Unsubscribe Endpoints
| Method | Endpoint | Auth | Response |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/questions/daily` | Bearer | `200 OK` today's LeetCode & GFG questions (metadata + link) |
| `GET` | `/api/subscriptions/unsubscribe` | Signed Token `?token=` | `200 OK` disables email for token's platform & returns confirmation page/JSON |
| `GET` | `/actuator/health` | Public | `200 OK` `{ status: "UP" }` |

---

## 3. HTTP Status Conventions
- `200 OK` / `201 Created` / `204 No Content` — Success.
- `400 Bad Request` — Validation or invalid state transition.
- `401 Unauthorized` — Missing, expired, or invalid JWT / service key.
- `403 Forbidden` — Role mismatch or accessing another student's / unassigned student's resources.
- `404 Not Found` — Resource does not exist.
- `409 Conflict` — Duplicate email, duplicate pending request, or active mentor conflict.
- `503 Service Unavailable` — Upstream dependency (`auth-service` lookup or external platform) unreachable.
