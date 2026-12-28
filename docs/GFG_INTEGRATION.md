# CodePulse — GeeksforGeeks Integration (Phase 5)

## 1. Data Source & Scope
- **Endpoint:** `GET https://www.geeksforgeeks.org/problem-of-the-day` (configurable via `GFG_BASE_URL`).
- **Status:** No official public REST API exists.
- **Scope:** Strictly daily question delivery only. **No** GFG account registration, username collection, submission tracking, or performance analytics are implemented.
- **Content mode:** Defaults to `METADATA_ONLY` / `SUMMARY_AND_LINK` with direct official `geeksforgeeks.org` link. Full copyrighted problem statements and editorials are never republished.

## 2. Components (`com.codepulse.core.integration.geeksforgeeks`)
- `GeeksForGeeksConfig` — independent `RestClient` timeouts & `ExternalCallExecutor`.
- `GeeksForGeeksClient` — fetches public POTD page HTML safely (no CAPTCHA/bot bypass, no aggressive retries on `403`).
- `GeeksForGeeksMapper` — Jsoup parser extracting permitted metadata (`og:title` / `h1`, canonical `geeksforgeeks.org` URL validated via `PlatformUrlValidator`, difficulty if present, expected time/auxiliary space complexity if present, and optional sanitized meta description via `HtmlSanitizer`). Challenge date uses `Asia/Kolkata`.
- `GeeksForGeeksService` — in-memory TTL cache with single-flight request deduplication keyed by IST date.

## 3. Reliability & Failure Isolation
- GFG retrieval is completely independent of LeetCode retrieval.
- If upstream fetch fails, `DailyQuestionService` falls back to the latest stored record flagged explicitly as `stale: true` (never mislabeling yesterday's problem as today's), or returns `contentAvailability: UNAVAILABLE`.
- Repeated persistence for `(GEEKSFORGEEKS, question_date)` is idempotent and never overwrites richer valid stored metadata with nulls.
