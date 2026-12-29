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
| `POST` | `/api/auth/register` | Public | `{ name, email, password }` | `201 Created` `{ message, user }` (role forced to `STUDENT`) |
| `POST` | `/api/auth/login` | Public | `{ email, password }` | `200 OK` `{ accessToken, tokenType, expiresIn, user }` + sets `cp_refresh_token` (HttpOnly) & `XSRF-TOKEN` cookies |
| `POST` | `/api/auth/logout` | Bearer JWT + CSRF | Cookie `cp_refresh_token`, Header `X-XSRF-TOKEN` | `200 OK` `{ message }`, revokes refresh token & clears cookies |
| `POST` | `/api/auth/refresh` | Refresh Cookie + CSRF | Cookie `cp_refresh_token`, Header `X-XSRF-TOKEN` | `200 OK` `{ accessToken, tokenType, expiresIn, user }` + rotates cookies |
| `GET` | `/api/auth/me` | Bearer JWT | — | `200 OK` `{ id, name, email, role, emailVerified, accountStatus }` |
| `POST` | `/api/auth/verify-email` | Public (rate-limited) | `{ token }` | `200 OK` `{ message }` |
| `POST` | `/api/auth/resend-verification` | Public (rate-limited) | `{ email }` | `200 OK` `{ message }` (generic anti-enumeration response) |
| `POST` | `/api/auth/forgot-password` | Public (rate-limited) | `{ email }` | `200 OK` `{ message }` (generic anti-enumeration response) |
| `POST` | `/api/auth/reset-password` | Public (rate-limited) | `{ token, newPassword }` | `200 OK` `{ message }` (revokes all active refresh tokens) |
| `GET` | `/internal/users/{userId}` | `X-Internal-Service-Key` | — | `200 OK` `{ userId, name, email, role, emailVerified, accountStatus }` |
| `POST` | `/internal/users/mentor-lookup` | `X-Internal-Service-Key` | `{ email }` | `200 OK` mentor projection only (`404` for non-mentors) |
| `GET` | `/actuator/health` | Public | — | `200 OK` `{ status: "UP" }` |

---

## 2. Core Service (`http://localhost:8082`)

### Student Endpoints (`ROLE_STUDENT`)
| Method | Endpoint | Request / Query | Response |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/student/profile` | `{ leetcodeUsername, leetcodeEmailEnabled?, gfgEmailEnabled? }` | `201 Created` (or `200 OK` idempotent repeat, `409 Conflict` incompatible duplicate, `400` if client sends `userId`/unknown field or enables emails while unverified) |
| `GET` | `/api/student/profile` | — | `200 OK` profile + preferences (`404` with `code: "PROFILE_NOT_FOUND"` if absent) |
| `PATCH` | `/api/student/profile` | `{ leetcodeUsername?, leetcodeEmailEnabled?, gfgEmailEnabled? }` | `200 OK` partial update preserving omitted fields |
| `GET` | `/api/student/stats` | — | `200 OK` lifetime solved, difficulty counts, weekly/monthly solved, streak (nullable), `lastSyncedAt`, data coverage |
| `GET` | `/api/student/reports/weekly` | `?weekStart=YYYY-MM-DD` (optional) | `200 OK` weekly report JSON |
| `GET` | `/api/student/reports/monthly` | `?year=YYYY&month=MM` (optional) | `200 OK` monthly report JSON |
| `POST` | `/api/student/mentor/request` | `{ mentorEmail }` | `201 Created` `PENDING` request (rate-limited, checks completed profile & mentor eligibility) |
| `GET` | `/api/student/mentor` | — | `200 OK` `{ currentStatus, activeMentor, pendingRequest, latestEndedRequest }` |
| `DELETE` | `/api/student/mentor/requests/{requestId}` | — | `200 OK` transitions student-owned `PENDING` request to `CANCELLED` |
| `DELETE` | `/api/student/mentor` | — | `200 OK` transitions active `ACCEPTED` mentorship to `REVOKED` (immediate access revocation) |
| `GET` | `/api/student/mentor/history` | `?page=0&size=10` | `200 OK` paginated mentorship history for authenticated student |

### Mentor Endpoints (`ROLE_MENTOR`)
| Method | Endpoint | Request / Query | Response |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/mentor/overview` | — | `200 OK` assigned count, active count, needing attention, weekly total, period comparisons *(Phase 9)* |
| `GET` | `/api/mentor/requests` | `?page=0&size=10` | `200 OK` paginated `PENDING` requests addressed to authenticated mentor |
| `PATCH` | `/api/mentor/requests/{id}/accept` | — | `200 OK` atomic transition to `ACCEPTED` (revalidates mentor & student exclusivity) |
| `PATCH` | `/api/mentor/requests/{id}/reject` | — | `200 OK` transitions mentor-owned `PENDING` request to `REJECTED` |
| `GET` | `/api/mentor/students` | `?search=&page=0&size=10` | `200 OK` paginated active (`ACCEPTED`) students searched by name or LeetCode username |
| `GET` | `/api/mentor/students/{id}` | — | `200 OK` active assigned student details (`403 ACCESS_DENIED` otherwise) |
| `DELETE` | `/api/mentor/students/{id}` | — | `200 OK` transitions active mentorship to `REVOKED` |
| `GET` | `/api/mentor/students/{id}/reports/weekly` | `?weekStart=YYYY-MM-DD` | `200 OK` weekly report (403 if not actively assigned) |
| `GET` | `/api/mentor/students/{id}/reports/monthly` | `?year=YYYY&month=MM` | `200 OK` monthly report (403 if not actively assigned) |

### Questions, Student LeetCode & Unsubscribe Endpoints
| Method | Endpoint | Auth | Response |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/questions/daily` | Bearer | `200 OK` `{ leetcode, geeksforgeeks }` independent daily challenge objects |
| `GET` | `/api/questions/daily/leetcode` | Bearer | `200 OK` LeetCode daily challenge (`stale`, `contentAvailability`, metadata, URL) |
| `GET` | `/api/questions/daily/geeksforgeeks` | Bearer | `200 OK` GFG Problem of the Day (`stale`, `contentAvailability`, metadata, URL) |
| `POST` | `/api/student/leetcode/verify` | `ROLE_STUDENT` (rate-limited) | `200 OK` `{ username, status: FOUND\|NOT_FOUND\|UNAVAILABLE, publicProfileExists, message, checkedAt }` |
| `GET` | `/api/student/leetcode/stats` | `ROLE_STUDENT` | `200 OK` cached normalized `LeetCodeProfileStats` (no fabricated missing data) |
| `GET` | `/api/subscriptions/unsubscribe` | Public `?token=` | `200 OK` read-only token check `{ platform, alreadyUnsubscribed, valid }` (scanner-safe) |
| `POST` | `/api/subscriptions/unsubscribe` | Public token (JSON body or `?token=`) | `200 OK` idempotently unsubscribes token's platform only (supports RFC 8058 One-Click) |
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
