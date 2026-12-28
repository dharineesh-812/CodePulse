import { useCallback, useEffect, useState } from 'react';
import { AlertCircle, CheckCircle2, RefreshCw } from 'lucide-react';
import AppHeader from '../../components/AppHeader';
import {
  acceptMentorRequest,
  getMentorRequests,
  rejectMentorRequest,
} from '../../services/mentorshipApi';
import { extractApiError } from '../../utils/authUtils';

function formatDate(value) {
  if (!value) return '—';
  return new Date(value).toLocaleDateString('en-IN', {
    year: 'numeric',
    month: 'short',
    day: 'numeric',
  });
}

export default function StudentRequests() {
  const [data, setData] = useState({ items: [], totalElements: 0, page: 0, totalPages: 0 });
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [processingId, setProcessingId] = useState(null);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadRequests = useCallback(async (targetPage = page) => {
    setLoading(true);
    setError('');
    try {
      const res = await getMentorRequests(targetPage, 10);
      setData(res);
    } catch (err) {
      setError(extractApiError(err, 'Unable to load pending student requests.'));
    } finally {
      setLoading(false);
    }
  }, [page]);

  useEffect(() => {
    loadRequests(page);
  }, [loadRequests, page]);

  async function handleAction(requestId, action) {
    setError('');
    setSuccess('');
    setProcessingId(requestId);
    try {
      if (action === 'accept') {
        await acceptMentorRequest(requestId);
        setSuccess('Request accepted. The student now appears in My Students.');
      } else {
        await rejectMentorRequest(requestId);
        setSuccess('Request rejected.');
      }
      await loadRequests(page);
    } catch (err) {
      setError(extractApiError(err, `Could not ${action} request.`));
      await loadRequests(page);
    } finally {
      setProcessingId(null);
    }
  }

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      <AppHeader />
      <main className="mx-auto max-w-5xl px-6 py-10">
        <div className="rounded-lg border border-slate-200 bg-white p-6">
          <div className="flex flex-wrap items-center justify-between gap-4">
            <div>
              <h1 className="text-xl font-semibold text-slate-900">Student Requests</h1>
              <p className="mt-1 text-xs text-slate-600">
                Pending mentorship requests addressed to your account:{' '}
                <span className="font-semibold text-slate-900">{data.totalElements}</span>
              </p>
            </div>
            <button
              type="button"
              onClick={() => loadRequests(page)}
              disabled={loading || processingId !== null}
              className="inline-flex items-center gap-1 rounded border border-slate-300 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-60"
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

          {success && (
            <div className="mt-4 flex items-center gap-2 rounded border border-emerald-200 bg-emerald-50 px-3 py-2 text-xs text-emerald-800">
              <CheckCircle2 className="h-4 w-4 shrink-0" />
              <span>{success}</span>
            </div>
          )}

          {loading ? (
            <p className="mt-6 text-sm text-slate-500">Loading requests...</p>
          ) : data.items.length === 0 ? (
            <div className="mt-6 rounded border border-slate-200 bg-slate-50 p-8 text-center text-sm text-slate-600">
              No pending student requests.
            </div>
          ) : (
            <div className="mt-6 overflow-x-auto">
              <table className="w-full border-collapse text-left text-sm">
                <thead>
                  <tr className="border-b border-slate-200 text-xs font-medium uppercase tracking-wide text-slate-500">
                    <th className="py-2.5 pr-4">Student</th>
                    <th className="py-2.5 pr-4">Email</th>
                    <th className="py-2.5 pr-4">LeetCode</th>
                    <th className="py-2.5 pr-4">Requested</th>
                    <th className="py-2.5 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {data.items.map((req) => {
                    const busy = processingId === req.requestId;
                    return (
                      <tr key={req.requestId}>
                        <td className="py-3 pr-4 font-medium text-slate-900">{req.studentName || 'Student'}</td>
                        <td className="py-3 pr-4 text-xs text-slate-600">{req.studentEmail || '—'}</td>
                        <td className="py-3 pr-4 font-mono text-xs text-slate-800">{req.leetcodeUsername}</td>
                        <td className="py-3 pr-4 text-xs text-slate-600">{formatDate(req.requestedAt)}</td>
                        <td className="py-3 text-right">
                          <div className="inline-flex gap-2">
                            <button
                              type="button"
                              disabled={busy || processingId !== null}
                              onClick={() => handleAction(req.requestId, 'accept')}
                              className="rounded bg-slate-900 px-3 py-1.5 text-xs font-medium text-white hover:bg-slate-800 disabled:opacity-60"
                            >
                              {busy ? 'Processing...' : 'Accept'}
                            </button>
                            <button
                              type="button"
                              disabled={busy || processingId !== null}
                              onClick={() => handleAction(req.requestId, 'reject')}
                              className="rounded border border-slate-300 px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-60"
                            >
                              Reject
                            </button>
                          </div>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )}

          {data.totalPages > 1 && (
            <div className="mt-4 flex items-center justify-end gap-2 text-xs">
              <button
                type="button"
                disabled={page === 0}
                onClick={() => setPage((p) => Math.max(0, p - 1))}
                className="rounded border border-slate-300 px-2.5 py-1 disabled:opacity-50"
              >
                Previous
              </button>
              <span className="text-slate-600">
                Page {data.page + 1} of {data.totalPages}
              </span>
              <button
                type="button"
                disabled={page + 1 >= data.totalPages}
                onClick={() => setPage((p) => p + 1)}
                className="rounded border border-slate-300 px-2.5 py-1 disabled:opacity-50"
              >
                Next
              </button>
            </div>
          )}
        </div>
      </main>
    </div>
  );
}
