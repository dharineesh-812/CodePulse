# CodePulse — LeetCode Integration (Phase 5)

## 1. Data Source & Legal Caveat
- **Endpoint:** `POST https://leetcode.com/graphql` (configurable via `LEETCODE_BASE_URL`).
- **Status:** Unofficial internal GraphQL endpoint — **not** an officially supported public API.
- **Content mode:** Defaults strictly to `METADATA_ONLY` (title, slug, difficulty, challenge date, external ID, topic tags, official `leetcode.com` URL). Full copyrighted problem statements, test cases, and editorials are never redistributed.

## 2. Implemented Queries
1. `activeDailyCodingChallengeQuestion` — daily challenge metadata (`UTC` challenge date).
2. `matchedUser` — public profile existence check & `submitStatsGlobal.acSubmissionNum` (`All`, `Easy`, `Medium`, `Hard`).
3. `recentAcSubmissionList` — recent accepted submissions (capped at 20; never treated as full history).

## 3. Components (`com.codepulse.core.integration.leetcode`)
- `LeetCodeConfig` — dedicated `RestClient` with independent connect/read timeouts & `ExternalCallExecutor`.
- `LeetCodeClient` — executes GraphQL queries safely with bounded concurrency, sliding-window rate limiting, retry with exponential backoff + jitter on transient `5xx`/network/`429` (`Retry-After` honored), and **no** retry on `400`/`403`/`404`/GraphQL errors.
- `LeetCodeMapper` — validates URLs via `PlatformUrlValidator`, normalizes difficulties (`EASY`/`MEDIUM`/`HARD`/`UNKNOWN`), omits unavailable fields (never fabricates zero counts or calendar data).
- `LeetCodeService` — in-memory TTL cache with single-flight request deduplication.

## 4. Public Profile Existence vs Ownership
- `POST /api/student/leetcode/verify` checks **public profile existence only**, returning `FOUND`, `NOT_FOUND`, or `UNAVAILABLE`.
- Existence does **not** prove account ownership.
- Upstream outages (`UNAVAILABLE`) never overwrite an existing `FOUND` status.
- Changing `leetcodeUsername` resets `leetcode_verification_status = 'UNVERIFIED'`, `leetcode_username_verified = false`, and `leetcode_verified_at = null`.

## 5. Available Endpoints
- `GET /api/questions/daily/leetcode`
- `POST /api/student/leetcode/verify` (`ROLE_STUDENT`, rate-limited)
- `GET /api/student/leetcode/stats` (`ROLE_STUDENT`, cached)
