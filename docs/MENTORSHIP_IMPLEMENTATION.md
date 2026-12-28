# CodePulse — Mentorship Implementation (Phase 4)

## 1. Workflow & Lifecycle

Mentorship is optional: students can use CodePulse without a mentor.

### Allowed State Transitions
```mermaid
stateDiagram-v2
    [*] --> PENDING: Student requests eligible mentor
    PENDING --> ACCEPTED: Intended mentor accepts
    PENDING --> REJECTED: Intended mentor rejects
    PENDING --> CANCELLED: Requesting student cancels
    ACCEPTED --> REVOKED: Student or mentor ends mentorship
```

- `REJECTED`, `CANCELLED`, and `REVOKED` rows are immutable historical records. Reconnecting with a previous mentor always creates a new `PENDING` row.
- Any disallowed transition returns `409 Conflict` with `code: "INVALID_MENTORSHIP_TRANSITION"`.

### Mentor Switching Rule (MVP)
Students must cancel an existing `PENDING` request or revoke their active `ACCEPTED` mentorship before sending a request to a different mentor.

---

## 2. Database & Concurrency Protection

Migration `V3__update_mentor_students_for_phase4.sql` preserves `V1` and `V2` untouched and extends `mentor_students`:
- Expands `chk_mentor_students_status` to include `CANCELLED`.
- Adds `updated_at` (`TIMESTAMPTZ`) and `version` (`BIGINT`, JPA `@Version`).
- Adds `idx_mentor_students_student_requested (student_id, requested_at DESC)`.
- Existing PostgreSQL partial unique indexes from `V1` remain active:
  - `ux_mentor_students_one_active` (`student_id` WHERE `status = 'ACCEPTED'`)
  - `ux_mentor_students_one_pending` (`student_id` WHERE `status = 'PENDING'`)

Three layers prevent races:
1. `PESSIMISTIC_WRITE` row locks on `student_profiles` and `mentor_students` inside `@Transactional` methods.
2. `@Version` optimistic locking on `MentorStudent`.
3. PostgreSQL partial unique indexes enforcing single `PENDING` and single `ACCEPTED` per student.

---

## 3. Authorization & Anti-Abuse Rules

- **`MentorshipAuthorizationService.canAccessStudent(mentorUserId, studentProfileId)`:** Queries live DB state strictly for `status = 'ACCEPTED'`. Designed to be reused by future weekly/monthly report endpoints (Phases 7–9).
- **Immediate revocation:** Setting status to `REVOKED` causes subsequent mentor requests to return `403 ACCESS_DENIED`.
- **Internal lookup safety:** `POST /internal/users/mentor-lookup` remains restricted by `X-Internal-Service-Key`; no public mentor directory exists.
- **Rate limiting:** `RequestRateLimiter` limits `POST /api/student/mentor/request` per authenticated student (default 10 requests per 15 minutes, returning `429 RATE_LIMITED`).
- **No mentorship emails:** All status updates appear inside the dashboard only.

---

## 4. Error Codes
- `PROFILE_NOT_FOUND` (`404`)
- `MENTOR_NOT_AVAILABLE` (`404` — nonexistent, student email, or self-request)
- `MENTOR_NOT_ELIGIBLE` (`400` / `403` — unverified or inactive mentor)
- `ACTIVE_MENTOR_EXISTS` (`409`)
- `PENDING_REQUEST_EXISTS` (`409`)
- `MENTORSHIP_NOT_FOUND` (`404`)
- `INVALID_MENTORSHIP_TRANSITION` (`409`)
- `ACCESS_DENIED` (`403`)
- `UPSTREAM_UNAVAILABLE` (`503`)
- `RATE_LIMITED` (`429`)
