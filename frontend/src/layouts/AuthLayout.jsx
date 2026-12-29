import { Link } from 'react-router-dom';
import { CheckCircle2 } from 'lucide-react';
import BrandLogo from '../components/common/BrandLogo';
import ThemeToggle from '../components/common/ThemeToggle';

export default function AuthLayout({ title, subtitle, children }) {
  return (
    <div className="grid min-h-screen bg-[var(--bg-main)] lg:grid-cols-2">
      {/* Left branding panel (desktop) */}
      <div className="hidden flex-col justify-between border-r border-[var(--border-subtle)] bg-slate-900 p-10 text-slate-100 lg:flex">
        <Link to="/" className="inline-flex">
          <span className="[&_span]:text-white">
            <BrandLogo showTagline />
          </span>
        </Link>

        <div className="max-w-md space-y-6">
          <h2 className="text-2xl font-semibold tracking-tight text-white">
            Build better coding habits, one problem at a time.
          </h2>
          <p className="text-sm leading-6 text-slate-300">
            CodePulse delivers separate daily LeetCode and GeeksforGeeks challenges and connects
            students with mentors through clean, dashboard-first workflows.
          </p>
          <ul className="space-y-2.5 text-xs text-slate-300">
            <li className="flex items-center gap-2">
              <CheckCircle2 className="h-4 w-4 text-indigo-400" />
              Separate daily HTML emails for LeetCode &amp; GFG
            </li>
            <li className="flex items-center gap-2">
              <CheckCircle2 className="h-4 w-4 text-indigo-400" />
              RS256 JWT authentication with HttpOnly refresh sessions
            </li>
            <li className="flex items-center gap-2">
              <CheckCircle2 className="h-4 w-4 text-indigo-400" />
              Explicit mentor approval &amp; instant access revocation
            </li>
          </ul>
        </div>

        <p className="font-mono text-[11px] text-slate-400">
          {'// Practice consistently. Progress confidently.'}
        </p>
      </div>

      {/* Right form panel */}
      <div className="flex flex-col px-4 py-6 sm:px-8">
        <div className="flex items-center justify-between">
          <Link to="/" className="lg:invisible">
            <BrandLogo />
          </Link>
          <ThemeToggle />
        </div>

        <div className="mx-auto flex w-full max-w-sm flex-1 flex-col justify-center py-8">
          <h1 className="text-2xl font-semibold tracking-tight text-[var(--text-main)]">{title}</h1>
          {subtitle && (
            <p className="mt-1.5 text-sm text-[var(--text-secondary)]">{subtitle}</p>
          )}
          <div className="mt-6">{children}</div>
        </div>
      </div>
    </div>
  );
}
