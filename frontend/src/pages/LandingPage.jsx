import { Link } from 'react-router-dom';
import { ArrowRight, Code2, Mail, ShieldCheck, Users } from 'lucide-react';
import PublicLayout from '../layouts/PublicLayout';
import Button from '../components/ui/Button';
import Card from '../components/ui/Card';
import Badge from '../components/ui/Badge';

export default function LandingPage() {
  return (
    <PublicLayout>
      <main>
        {/* Hero */}
        <section className="mx-auto max-w-6xl px-4 pb-14 pt-14 sm:px-6 md:pt-20">
          <div className="grid items-center gap-10 lg:grid-cols-2">
            <div>
              <h1 className="text-3xl font-semibold tracking-tight text-[var(--text-main)] sm:text-4xl lg:text-[42px] lg:leading-[1.12]">
                Build better coding habits, one problem at a time.
              </h1>
              <p className="mt-4 max-w-xl text-base leading-7 text-[var(--text-secondary)]">
                Receive daily coding challenges, track your progress and stay connected with your
                mentor through one unified platform.
              </p>
              <div className="mt-7 flex flex-wrap items-center gap-3">
                <Link to="/register">
                  <Button size="lg">
                    Get Started
                    <ArrowRight className="h-4 w-4" />
                  </Button>
                </Link>
                <a href="#features">
                  <Button variant="secondary" size="lg">Explore Features</Button>
                </a>
              </div>
            </div>

            {/* Clean illustrative interface preview */}
            <div className="rounded-xl border border-[var(--border-subtle)] bg-[var(--bg-surface)] p-4 shadow-sm">
              <div className="flex items-center justify-between border-b border-[var(--border-subtle)] pb-3">
                <span className="font-mono text-[11px] text-[var(--text-secondary)]">
                  student / daily-challenges
                </span>
                <Badge tone="neutral">Illustrative preview</Badge>
              </div>
              <div className="mt-4 space-y-3">
                <div className="rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-main)] p-3.5">
                  <div className="flex items-center justify-between">
                    <span className="text-[11px] font-semibold uppercase tracking-wide text-[var(--text-secondary)]">
                      LeetCode Daily Challenge
                    </span>
                    <Badge tone="warning">MEDIUM</Badge>
                  </div>
                  <p className="mt-1.5 text-sm font-semibold text-[var(--text-main)]">
                    Separate daily email &amp; direct problem link
                  </p>
                  <p className="mt-1 text-xs text-[var(--text-secondary)]">
                    Delivered independently at 7:00 AM IST with safe formatting and one-click unsubscribe.
                  </p>
                </div>
                <div className="rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-main)] p-3.5">
                  <div className="flex items-center justify-between">
                    <span className="text-[11px] font-semibold uppercase tracking-wide text-[var(--text-secondary)]">
                      GeeksforGeeks POTD
                    </span>
                    <Badge tone="success">EASY</Badge>
                  </div>
                  <p className="mt-1.5 text-sm font-semibold text-[var(--text-main)]">
                    Independent GFG email &amp; complexity metadata
                  </p>
                  <p className="mt-1 text-xs text-[var(--text-secondary)]">
                    Opt in or out of LeetCode and GFG emails separately from your settings.
                  </p>
                </div>
              </div>
            </div>
          </div>
        </section>

        {/* Features */}
        <section id="features" className="border-t border-[var(--border-subtle)] bg-[var(--bg-surface)] py-14">
          <div className="mx-auto max-w-6xl px-4 sm:px-6">
            <h2 className="text-2xl font-semibold tracking-tight text-[var(--text-main)]">
              Built for disciplined placement preparation
            </h2>
            <p className="mt-2 max-w-2xl text-sm text-[var(--text-secondary)]">
              Focused, dependable workflows without clutter or noisy notifications.
            </p>
            <div className="mt-8 grid gap-4 md:grid-cols-3">
              <Card>
                <Mail className="h-5 w-5 text-[#6366F1] dark:text-[#818CF8]" />
                <h3 className="mt-3 text-sm font-semibold text-[var(--text-main)]">
                  Separate Daily Emails
                </h3>
                <p className="mt-1.5 text-xs leading-5 text-[var(--text-secondary)]">
                  Receive LeetCode and GeeksforGeeks challenges in separate clean HTML emails with
                  no editorials or solutions.
                </p>
              </Card>
              <Card>
                <Code2 className="h-5 w-5 text-[#6366F1] dark:text-[#818CF8]" />
                <h3 className="mt-3 text-sm font-semibold text-[var(--text-main)]">
                  Dashboard-Only Tracking
                </h3>
                <p className="mt-1.5 text-xs leading-5 text-[var(--text-secondary)]">
                  Public LeetCode profile checks are live; weekly and monthly performance reports
                  will appear strictly inside dashboards in upcoming phases.
                </p>
              </Card>
              <Card>
                <Users className="h-5 w-5 text-[#6366F1] dark:text-[#818CF8]" />
                <h3 className="mt-3 text-sm font-semibold text-[var(--text-main)]">
                  Mentor Collaboration
                </h3>
                <p className="mt-1.5 text-xs leading-5 text-[var(--text-secondary)]">
                  Students request mentors by email; mentors approve requests and lose access
                  immediately whenever a mentorship ends.
                </p>
              </Card>
            </div>
          </div>
        </section>

        {/* How it works */}
        <section id="how-it-works" className="py-14">
          <div className="mx-auto max-w-6xl px-4 sm:px-6">
            <h2 className="text-2xl font-semibold tracking-tight text-[var(--text-main)]">
              How it works
            </h2>
            <div className="mt-8 grid gap-4 md:grid-cols-3">
              {[
                {
                  step: '01',
                  title: 'Create & verify your account',
                  desc: 'Register as a student, verify your email, and set your LeetCode username.',
                },
                {
                  step: '02',
                  title: 'Choose subscriptions & mentor',
                  desc: 'Toggle LeetCode and GFG daily emails independently and optionally request a mentor.',
                },
                {
                  step: '03',
                  title: 'Practice consistently',
                  desc: 'Open daily challenges from your inbox or dashboard with direct links to solve.',
                },
              ].map((item) => (
                <Card key={item.step}>
                  <span className="font-mono text-xs font-semibold text-[#6366F1] dark:text-[#818CF8]">
                    {item.step}
                  </span>
                  <h3 className="mt-2 text-sm font-semibold text-[var(--text-main)]">{item.title}</h3>
                  <p className="mt-1.5 text-xs leading-5 text-[var(--text-secondary)]">{item.desc}</p>
                </Card>
              ))}
            </div>
          </div>
        </section>

        {/* Student & Mentor Workflows */}
        <section className="border-t border-[var(--border-subtle)] bg-[var(--bg-surface)] py-14">
          <div className="mx-auto grid max-w-6xl gap-6 px-4 sm:px-6 md:grid-cols-2">
            <Card id="students" className="bg-[var(--bg-main)]">
              <Badge tone="brand">For Students</Badge>
              <h3 className="mt-3 text-lg font-semibold text-[var(--text-main)]">
                Daily focus without inbox clutter
              </h3>
              <p className="mt-2 text-xs leading-6 text-[var(--text-secondary)]">
                Manage LeetCode username checks, independent daily email toggles, and mentorship
                status from a single distraction-free workspace.
              </p>
              <Link to="/register" className="mt-4 inline-block">
                <Button size="sm">Create student account</Button>
              </Link>
            </Card>

            <Card id="mentors" className="bg-[var(--bg-main)]">
              <div className="flex items-center gap-2">
                <Badge tone="neutral">For Mentors</Badge>
                <ShieldCheck className="h-4 w-4 text-[var(--text-secondary)]" />
              </div>
              <h3 className="mt-3 text-lg font-semibold text-[var(--text-main)]">
                Explicit, revocable student oversight
              </h3>
              <p className="mt-2 text-xs leading-6 text-[var(--text-secondary)]">
                Mentor accounts are provisioned securely. Review incoming student requests, search
                assigned students, and end mentorships with immediate access revocation.
              </p>
              <Link to="/login" className="mt-4 inline-block">
                <Button variant="secondary" size="sm">Mentor sign in</Button>
              </Link>
            </Card>
          </div>
        </section>
      </main>
    </PublicLayout>
  );
}
