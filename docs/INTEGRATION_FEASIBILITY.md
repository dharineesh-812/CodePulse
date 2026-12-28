# CodePulse — Integration Feasibility & Content Redistribution Assessment

*Updated after Phase 5B read-only live feasibility checks (2026-12-28).*

## 1. Summary Matrix

| Platform | Official Public API | Observed Live Check (2026-12-28) | Anti-Bot / Stability Risk | Copyright / Redistribution Status |
| :--- | :---: | :--- | :--- | :--- |
| **LeetCode** | **No** | `POST https://leetcode.com/graphql` returned `200 OK` for `activeDailyCodingChallengeQuestion` & `matchedUser` | Medium–High (undocumented internal GraphQL; schema changes / Cloudflare / rate limits possible) | **Strict** — full problem text/test cases/editorials are copyrighted; default to `METADATA_ONLY` + official link |
| **GeeksforGeeks** | **No** | `GET https://www.geeksforgeeks.org/problem-of-the-day` returned `200 OK` | High (no documented public API; UI HTML & internal endpoints may change or restrict bots) | **Strict** — problem statements/editorials owned by Sanchhaya Education Pvt. Ltd.; default to `METADATA_ONLY` + official link |

---

## 2. Verified Live LeetCode Findings (Read-Only PoC)

### Daily Challenge (`activeDailyCodingChallengeQuestion`)
Verified live response (2026-12-28):
- `date`: `"2026-12-28"`
- `link`: `"/problems/minimum-lights-to-illuminate-a-road/"`
- `question.questionFrontendId`: `"3964"`
- `question.title`: `"Minimum Lights to Illuminate a Road"`
- `question.titleSlug`: `"minimum-lights-to-illuminate-a-road"`
- `question.difficulty`: `"Medium"`
- `question.isPaidOnly`: `false`
- `question.topicTags`: `[{ "name": "Array", "slug": "array" }, { "name": "Prefix Sum", "slug": "prefix-sum" }]`

### Public Profile Stats (`matchedUser`)
Verified live response for public handle `LeetCode`:
- `username`: `"LeetCode"`
- `submitStatsGlobal.acSubmissionNum`: array of `{ difficulty: "All" | "Easy" | "Medium" | "Hard", count: <int> }`

### Available vs Unavailable Fields
- **Available publicly (metadata & public counts):** external ID, title, slug, difficulty, challenge date, paidOnly flag, topic tags, official URL, lifetime Easy/Medium/Hard/All solved counts, recent public accepted submissions (capped ~20), optional public activity calendar/topic stats where returned.
- **Not redistributed / unavailable:** full copyrighted problem statement HTML, editorial/solutions, private user history beyond recent AC cap, private account credentials.
- **Ownership caveat:** Public profile existence does **not** prove a student owns that LeetCode account.

---

## 3. Verified Live GeeksforGeeks Findings (Read-Only PoC)

- `GET https://www.geeksforgeeks.org/problem-of-the-day` returned HTTP `200 OK` (no CAPTCHA encountered on a single benign request).
- **No official public API** exists for GeeksforGeeks POTD.
- **Terms & Redistribution:** Automated scraping and republishing of full problem statements/examples/editorials is restricted.
- **Recommended Strategy:**
  - Use a modular `GeeksForGeeksClient` that extracts only permitted metadata (title, difficulty, challenge date, official URL, and complexity metadata only if clearly exposed in permitted page metadata) using Jsoup safely.
  - Validate URLs strictly against `geeksforgeeks.org` domains.
  - If extraction fails or returns incomplete markup (e.g., JS-rendered or blocked), fail gracefully with `METADATA_ONLY` / manual fallback without bypassing bot protections or crashing Core Service.
  - GFG is scoped strictly to daily question delivery (no GFG accounts, usernames, or analytics).

---

## 4. Integration Architecture & Reliability Controls

- **Content mode default:** `METADATA_ONLY` / `SUMMARY_AND_LINK` (preserves safe nullable columns for `problem_html`, `examples`, `constraints`, `expected_time_complexity`, `expected_auxiliary_space_complexity` if explicit permission is ever obtained).
- **Single-fetch caching:** Fetch each platform's daily question **once**, validate its challenge date (never label yesterday's problem as today's), persist in PostgreSQL `daily_questions` (`UNIQUE (platform, question_date)`), and reuse across all students.
- **Reliability:** Configurable connect/read timeouts, bounded exponential backoff with jitter for transient `5xx`/network errors only, honor `Retry-After` on `429`, **never** retry `400`/`403`/`404`/invalid schema, in-process caching + request deduplication, independent failure isolation (LeetCode failure never blocks GFG).
- **Sanitization:** Jsoup safelist sanitizing any permitted HTML fragment; domain allowlisting for URLs (`leetcode.com`, `geeksforgeeks.org`). Never render raw external HTML in React.
- **Tests:** Automated tests run exclusively against local stubbed/mocked HTTP responses (never hitting live coding platforms).
