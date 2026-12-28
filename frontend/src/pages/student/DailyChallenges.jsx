import { useCallback, useEffect, useState } from 'react';
import { AlertCircle, ExternalLink, RefreshCw } from 'lucide-react';
import AppHeader from '../../components/AppHeader';
import { getDailyQuestions } from '../../services/questionApi';
import { extractApiError } from '../../utils/authUtils';

function difficultyStyle(difficulty) {
  switch (difficulty) {
    case 'EASY':
      return 'border-emerald-200 bg-emerald-50 text-emerald-800';
    case 'MEDIUM':
      return 'border-amber-200 bg-amber-50 text-amber-800';
    case 'HARD':
      return 'border-red-200 bg-red-50 text-red-800';
    default:
      return 'border-slate-200 bg-slate-100 text-slate-700';
  }
}

function ChallengeCard({ label, question, loading, onRetry }) {
  return (
    <section className="flex flex-col rounded-lg border border-slate-200 bg-white p-5">
      <div className="flex items-center justify-between gap-2">
        <span className="text-xs font-semibold uppercase tracking-wide text-slate-500">{label}</span>
        {question?.difficulty && question.difficulty !== 'UNKNOWN' && (
          <span className={`rounded border px-2 py-0.5 text-[11px] font-medium ${difficultyStyle(question.difficulty)}`}>
            {question.difficulty}
          </span>
        )}
      </div>

      {loading ? (
        <p className="mt-4 text-sm text-slate-500">Loading challenge...</p>
      ) : !question || question.contentAvailability === 'UNAVAILABLE' ? (
        <div className="mt-4 space-y-3 text-xs text-slate-600">
          <div className="flex items-start gap-2 rounded border border-amber-200 bg-amber-50 px-3 py-2 text-amber-900">
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
            <span>{question?.errorMessage || 'Challenge is currently unavailable.'}</span>
          </div>
          <button
            type="button"
            onClick={onRetry}
            className="inline-flex items-center gap-1 rounded border border-slate-300 px-2.5 py-1 font-medium text-slate-700 hover:bg-slate-50"
          >
            <RefreshCw className="h-3.5 w-3.5" />
            Retry
          </button>
        </div>
      ) : (
        <div className="mt-3 flex flex-1 flex-col">
          <h2 className="text-base font-semibold text-slate-900">{question.title}</h2>
          <p className="mt-1 text-xs text-slate-600">
            Challenge date: <span className="font-medium text-slate-800">{question.questionDate}</span>
            {question.sourceTimezone ? ` (${question.sourceTimezone})` : ''}
          </p>

          {question.stale && (
            <div className="mt-2 rounded border border-amber-200 bg-amber-50 px-2.5 py-1.5 text-[11px] text-amber-900">
              Showing stored challenge from {question.questionDate} (latest live fetch unavailable).
            </div>
          )}

          {(question.expectedTimeComplexity || question.expectedAuxiliarySpaceComplexity) && (
            <div className="mt-3 space-y-1 rounded border border-slate-100 bg-slate-50 p-2.5 font-mono text-[11px] text-slate-700">
              {question.expectedTimeComplexity && <div>Time: {question.expectedTimeComplexity}</div>}
              {question.expectedAuxiliarySpaceComplexity && <div>Space: {question.expectedAuxiliarySpaceComplexity}</div>}
            </div>
          )}

          <p className="mt-3 text-[11px] text-slate-500">
            Content mode: {question.contentAvailability} — open the official page to read the full statement safely.
          </p>

          <div className="mt-auto pt-4">
            <a
              href={question.problemUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex items-center gap-1.5 rounded bg-slate-900 px-3 py-1.5 text-xs font-medium text-white hover:bg-slate-800"
            >
              Solve Problem
              <ExternalLink className="h-3.5 w-3.5" />
            </a>
          </div>
        </div>
      )}
    </section>
  );
}

export default function DailyChallenges() {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadChallenges = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const res = await getDailyQuestions();
      setData(res);
    } catch (err) {
      setError(extractApiError(err, 'Unable to load daily challenges.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadChallenges();
  }, [loadChallenges]);

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      <AppHeader />
      <main className="mx-auto max-w-5xl px-6 py-10">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <h1 className="text-xl font-semibold text-slate-900">Daily Coding Challenges</h1>
            <p className="mt-1 text-xs text-slate-600">
              Separate daily questions from LeetCode and GeeksforGeeks. No solutions or editorials are displayed.
            </p>
          </div>
          <button
            type="button"
            onClick={loadChallenges}
            disabled={loading}
            className="inline-flex items-center gap-1 rounded border border-slate-300 bg-white px-2.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-60"
          >
            <RefreshCw className="h-3.5 w-3.5" />
            Refresh
          </button>
        </div>

        {error && (
          <div role="alert" className="mt-4 flex items-start gap-2 rounded border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-700">
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
            <span>{error}</span>
          </div>
        )}

        <div className="mt-6 grid gap-4 md:grid-cols-2">
          <ChallengeCard
            label="LeetCode Daily Challenge"
            question={data?.leetcode}
            loading={loading}
            onRetry={loadChallenges}
          />
          <ChallengeCard
            label="GeeksforGeeks Problem of the Day"
            question={data?.geeksforgeeks}
            loading={loading}
            onRetry={loadChallenges}
          />
        </div>
      </main>
    </div>
  );
}
