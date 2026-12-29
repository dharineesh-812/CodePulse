import { useCallback, useEffect, useState } from 'react';
import { ChevronDown, ChevronUp, ExternalLink, RefreshCw } from 'lucide-react';
import StudentLayout from '../../layouts/StudentLayout';
import PageHeader from '../../components/common/PageHeader';
import Card from '../../components/ui/Card';
import Badge from '../../components/ui/Badge';
import Button from '../../components/ui/Button';
import Skeleton from '../../components/ui/Skeleton';
import ErrorState from '../../components/ui/ErrorState';
import { getDailyQuestions } from '../../services/questionApi';
import coreApi from '../../services/coreApi';
import { extractApiError } from '../../utils/authUtils';

function difficultyTone(difficulty) {
  if (difficulty === 'EASY') return 'success';
  if (difficulty === 'MEDIUM') return 'warning';
  if (difficulty === 'HARD') return 'danger';
  return 'neutral';
}

function ChallengeCard({ label, question, loading, subscribed, onRetry }) {
  const [expanded, setExpanded] = useState(false);

  return (
    <Card className="flex flex-col">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <span className="text-[11px] font-semibold uppercase tracking-wide text-[var(--text-secondary)]">
          {label}
        </span>
        <div className="flex items-center gap-1.5">
          {subscribed !== null && (
            <Badge tone={subscribed ? 'brand' : 'neutral'}>
              {subscribed ? 'Email On' : 'Email Off'}
            </Badge>
          )}
          {question?.difficulty && question.difficulty !== 'UNKNOWN' && (
            <Badge tone={difficultyTone(question.difficulty)}>{question.difficulty}</Badge>
          )}
        </div>
      </div>

      {loading ? (
        <div className="mt-4 space-y-2.5">
          <Skeleton className="h-5 w-3/4" />
          <Skeleton className="h-4 w-1/2" />
          <Skeleton className="h-9 w-32 mt-4" />
        </div>
      ) : !question || question.contentAvailability === 'UNAVAILABLE' ? (
        <div className="mt-4">
          <ErrorState
            message={question?.errorMessage || 'Challenge is currently unavailable.'}
            onRetry={onRetry}
          />
        </div>
      ) : (
        <div className="mt-3 flex flex-1 flex-col">
          <h2 className="text-lg font-semibold text-[var(--text-main)]">{question.title}</h2>
          <p className="mt-1 text-xs text-[var(--text-secondary)]">
            Challenge date: <span className="font-medium text-[var(--text-main)]">{question.questionDate}</span>
            {question.sourceTimezone ? ` (${question.sourceTimezone})` : ''}
          </p>

          {question.stale && (
            <div className="mt-3 rounded-lg border border-amber-200 bg-amber-50 px-3 py-2 text-[11px] text-amber-900 dark:border-amber-700/60 dark:bg-amber-950/40 dark:text-amber-200">
              Showing stored challenge from {question.questionDate} (latest live fetch unavailable).
            </div>
          )}

          {(question.expectedTimeComplexity || question.expectedAuxiliarySpaceComplexity) && (
            <div className="mt-3 space-y-1 rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-main)] p-3 font-mono text-[11px] text-[var(--text-main)]">
              {question.expectedTimeComplexity && <div>Time: {question.expectedTimeComplexity}</div>}
              {question.expectedAuxiliarySpaceComplexity && <div>Space: {question.expectedAuxiliarySpaceComplexity}</div>}
            </div>
          )}

          <button
            type="button"
            onClick={() => setExpanded((v) => !v)}
            className="mt-3 inline-flex items-center gap-1 self-start text-xs font-medium text-[var(--text-secondary)] hover:text-[var(--text-main)]"
          >
            {expanded ? <ChevronUp className="h-3.5 w-3.5" /> : <ChevronDown className="h-3.5 w-3.5" />}
            {expanded ? 'Hide details' : 'View details & freshness'}
          </button>

          {expanded && (
            <div className="mt-2 rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-main)] p-3 text-[11px] leading-5 text-[var(--text-secondary)]">
              <div>Content mode: <span className="font-medium text-[var(--text-main)]">{question.contentAvailability}</span></div>
              {question.fetchedAt && (
                <div>Fetched: <span className="font-medium text-[var(--text-main)]">{new Date(question.fetchedAt).toLocaleString('en-IN')}</span></div>
              )}
              <p className="mt-1">
                Open the official page to read the full statement safely. No solutions or editorials are included.
              </p>
            </div>
          )}

          <div className="mt-auto pt-5">
            <a
              href={question.problemUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex items-center gap-1.5 rounded-lg bg-[#6366F1] px-3.5 py-2 text-xs font-medium text-white transition-colors hover:bg-[#4F46E5] dark:bg-[#818CF8] dark:text-slate-950 dark:hover:bg-[#6366F1] dark:hover:text-white"
            >
              Solve Problem
              <ExternalLink className="h-3.5 w-3.5" />
            </a>
          </div>
        </div>
      )}
    </Card>
  );
}

export default function DailyChallenges() {
  const [data, setData] = useState(null);
  const [subs, setSubs] = useState({ leetcode: null, gfg: null });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadChallenges = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [qRes, pRes] = await Promise.allSettled([
        getDailyQuestions(),
        coreApi.get('/api/student/profile'),
      ]);
      if (qRes.status === 'fulfilled') {
        setData(qRes.value);
      } else {
        setError(extractApiError(qRes.reason, 'Unable to load daily challenges.'));
      }
      if (pRes.status === 'fulfilled') {
        setSubs({
          leetcode: Boolean(pRes.value.data.leetcodeEmailEnabled),
          gfg: Boolean(pRes.value.data.gfgEmailEnabled),
        });
      }
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadChallenges();
  }, [loadChallenges]);

  return (
    <StudentLayout title="Daily Challenges">
      <PageHeader
        title="Daily Coding Challenges"
        description="Separate daily questions from LeetCode and GeeksforGeeks. No solutions or editorials are displayed."
        actions={
          <Button variant="secondary" size="sm" onClick={loadChallenges} disabled={loading}>
            <RefreshCw className="h-3.5 w-3.5" />
            Refresh
          </Button>
        }
      />

      {error && (
        <div className="mb-4">
          <ErrorState message={error} onRetry={loadChallenges} />
        </div>
      )}

      <div className="grid gap-4 md:grid-cols-2">
        <ChallengeCard
          label="LeetCode Daily Challenge"
          question={data?.leetcode}
          loading={loading}
          subscribed={subs.leetcode}
          onRetry={loadChallenges}
        />
        <ChallengeCard
          label="GeeksforGeeks Problem of the Day"
          question={data?.geeksforgeeks}
          loading={loading}
          subscribed={subs.gfg}
          onRetry={loadChallenges}
        />
      </div>
    </StudentLayout>
  );
}
