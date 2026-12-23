# CodePulse — Integration Feasibility & Content Redistribution Assessment

## 1. Summary Matrix

| Platform | Official Public API | Unofficial / Public Endpoint | Anti-Bot / Stability Risk | Copyright / Redistribution Status |
| :--- | :---: | :--- | :--- | :--- |
| **LeetCode** | **No** | `https://leetcode.com/graphql` (`activeDailyCodingChallengeQuestion`, `matchedUser`, `recentAcSubmissionList`) | Medium–High (schema changes, Cloudflare/rate limits) | **Strict** — full problem text is copyrighted; link-back & summary preferred |
| **GeeksforGeeks** | **No** | Internal POTD frontend endpoints / public POTD page | High (undocumented, anti-scraping clauses) | **Strict** — problem statements & editorials are copyrighted; link-back & summary preferred |

---

## 2. LeetCode Integration Feasibility

- **Official API:** None provided by LeetCode.
- **Technical Mechanism:** Public GraphQL queries sent via Spring `RestClient`:
  - `activeDailyCodingChallengeQuestion`: date, title, titleSlug, difficulty, link, topicTags, paidOnly.
  - `matchedUser`: public solved counts (`submitStatsGlobal`), optional calendar/topic stats where exposed.
  - `recentAcSubmissionList`: recent accepted submissions for unique-problem tracking.
- **ToS & Redistribution Limitations:**
  - LeetCode's Terms of Service prohibit automated crawling/scraping, undue load, and competing redistribution of proprietary problem content.
  - Full problem descriptions, test cases, and editorials are copyrighted and **must not** be redistributed in bulk or republished verbatim in commercial/public products.
  - **CodePulse Design Choice:** Store and email problem **title, difficulty, date, topic tags, permitted short summary (if legally authorized), and official `Solve Problem` URL**. Never include solutions, editorials, or paywalled content.
- **Technical Controls:**
  - Short connect/read timeouts.
  - Limited retries with exponential backoff (never retrying 403/429 aggressively).
  - Fetch daily question **once per day** and cache in PostgreSQL.
  - Rate limit per-student sync requests.
  - Never bypass CAPTCHAs, Cloudflare challenges, authentication, or rate limits.
  - Development profile provides a clearly labeled `mock` integration provider (`INTEGRATION_MOCK_ENABLED=true`) so local testing never hammers LeetCode.

---

## 3. GeeksforGeeks Integration Feasibility

- **Official API:** None provided for public third-party apps.
- **Technical Mechanism:** GeeksforGeeks serves Problem of the Day (POTD) on `https://www.geeksforgeeks.org/problem-of-the-day` and internal backend endpoints used by its UI.
- **ToS & Redistribution Limitations:**
  - GeeksforGeeks' Terms of Use restrict automated scraping/extraction and redistribution of copyrighted problem statements, examples, and editorials owned by Sanchhaya Education Pvt. Ltd.
  - **CodePulse Design Choice:** Fetch minimal permitted POTD metadata (title, difficulty, problem URL, date, and permitted complexity metadata/summary if explicitly available and allowed). Sanitize any HTML fragment strictly with **Jsoup** safelists. Always link directly to the official GFG problem page.
  - GFG is used **exclusively** for daily question email delivery — **no GFG performance analytics** in the MVP.
- **Technical Controls:** Same timeout, single-daily-fetch, caching, retry/backoff, and dev mock provider pattern as LeetCode.

---

## 4. Safe Email Content Strategy

To remain compliant with both platforms' Terms of Service while meeting the project's UX requirements:
- Each email (`leetcode-daily.html`, `gfg-daily.html`) supports a `content_mode` flag (`SUMMARY_AND_LINK` by default; `FULL_SANITIZED` **only** if explicit permission/licensing is obtained).
- Emails are clean, white-background, dark-text HTML templates with inline CSS, section headings, monospace formatting for examples/constraints where permitted, an official **Solve Problem** button/link, and a signed **Unsubscribe** link.
- Never include solutions, editorials, performance stats, weekly/monthly reports, or mentorship notices.

---

## 5. Action Required / User Approval

Before Phase 5 implementation:
1. Confirm the default `SUMMARY_AND_LINK` mode for daily emails (recommended for ToS & copyright compliance).
2. Note that because both platforms lack official public APIs, live fetch reliability cannot be guaranteed in production without an official partnership/feed.
