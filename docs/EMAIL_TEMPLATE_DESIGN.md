# CodePulse — Email Template Design

## 1. Template Files (`core-service/src/main/resources/templates/email/`)
- `fragments/email-layout.html` — shared table-based inline-CSS header & footer with `</> CodePulse` branding.
- `leetcode-daily.html` & `leetcode-daily.txt` — Indigo accent (`#4f46e5`).
- `gfg-daily.html` & `gfg-daily.txt` — Emerald accent (`#059669`).

## 2. Design Constraints
- White/neutral background (`#f8fafc` outer, `#ffffff` body), dark readable text (`#0f172a`).
- Responsive table layout (`max-width: 600px`), inline CSS only.
- Monospace `<pre>` blocks for examples, constraints, and GFG complexity metadata.
- Zero JavaScript, zero external font links, zero tracking pixels, zero inline SVG (compatible with Gmail/Outlook).
- Permitted metadata / Jsoup-sanitized summary + official **Solve Problem** button + platform-specific **Unsubscribe** link.
- Plain-text alternative always sent via `MimeMessageHelper(message, true, "UTF-8")`.
