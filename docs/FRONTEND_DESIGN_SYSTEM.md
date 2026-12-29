# CodePulse — Frontend Design System

## 1. Visual Direction
Minimal, developer-oriented SaaS interface inspired by Linear, Vercel, GitHub, and LeetCode. Zero AI-generated imagery, zero excessive gradients, subtle `1px` borders, crisp contrast in both themes.

## 2. Color Tokens (`src/index.css` & `tailwind.config.js`)

| Token | Light Mode | Dark Mode |
| :--- | :--- | :--- |
| Primary (`--color-primary`) | `#6366F1` | `#818CF8` |
| Primary Hover | `#4F46E5` | `#6366F1` |
| Main Background (`--bg-main`) | `#F8FAFC` | `#0B1120` |
| Surface (`--bg-surface`) | `#FFFFFF` | `#111827` |
| Elevated (`--bg-elevated`) | `#F1F5F9` | `#1E293B` |
| Main Text (`--text-main`) | `#0F172A` | `#F8FAFC` |
| Secondary Text (`--text-secondary`) | `#64748B` | `#94A3B8` |
| Subtle Border (`--border-subtle`) | `#E2E8F0` | `#334155` |
| Success / Warning / Error | `#10B981` / `#F59E0B` / `#EF4444` | `#34D399` / `#FBBF24` / `#F87171` |

## 3. Typography & Spacing
- UI text: `Inter` with system sans fallbacks.
- Code / usernames / complexity: `JetBrains Mono` with system monospace fallbacks.
- 4px / 8px spacing scale; `16px` mobile padding, `28px` desktop page padding.
- Card radius: `12px` (`rounded-xl`); buttons & inputs: `8px` (`rounded-lg`).
- Motion: `150–250ms` transitions; respects `prefers-reduced-motion`.

## 4. Branding (`BrandLogo.jsx`)
Single reusable geometric SVG mark combining code brackets (`< >`) and a pulse waveform inside an Indigo rounded square, paired with the `CodePulse` wordmark and optional tagline: *"Practice consistently. Progress confidently."*

## 5. Theme System (`ThemeContext.jsx`)
Supports `light`, `dark`, and `system` preference persisted in `localStorage` (`codepulse-theme`). A tiny synchronous script in `index.html` applies the `dark` class before first paint to prevent flashing.
