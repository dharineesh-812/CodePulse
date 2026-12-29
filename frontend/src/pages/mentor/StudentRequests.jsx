import { useCallback, useEffect, useState } from 'react';
import { Inbox, RefreshCw } from 'lucide-react';
import MentorLayout from '../../layouts/MentorLayout';
import PageHeader from '../../components/common/PageHeader';
import Card from '../../components/ui/Card';
import Button from '../../components/ui/Button';
import Badge from '../../components/ui/Badge';
import Skeleton from '../../components/ui/Skeleton';
import EmptyState from '../../components/ui/EmptyState';
import ErrorState from '../../components/ui/ErrorState';
import { useToast } from '../../context/ToastContext';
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

function initials(name) {
  const s = (name || 'S').trim();
  const parts = s.split(/\s+/);
  return parts.length >= 2 ? (parts[0][0] + parts[1][0]).toUpperCase() : s.slice(0, 2).toUpperCase();
}

export default function StudentRequests() {
  const toast = useToast();
  const [data, setData] = useState({ items: [], totalElements: 0, page: 0, totalPages: 0 });
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [processingId, setProcessingId] = useState(null);
  const [error, setError] = useState('');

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
    setProcessingId(requestId);
    try {
      if (action === 'accept') {
        await acceptMentorRequest(requestId);
        toast.success('Request accepted. Student added to My Students.');
      } else {
        await rejectMentorRequest(requestId);
        toast.success('Request rejected.');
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
    <MentorLayout title="Student Requests" pendingCountOverride={data.totalElements}>
      <PageHeader
        title="Student Requests"
        description={`Pending mentorship requests addressed to your account: ${data.totalElements}`}
        actions={
          <Button variant="secondary" size="sm" onClick={() => loadRequests(page)} disabled={loading || processingId !== null}>
            <RefreshCw className="h-3.5 w-3.5" />
            Refresh
          </Button>
        }
      />

      {error && (
        <div className="mb-4">
          <ErrorState message={error} onRetry={() => loadRequests(page)} />
        </div>
      )}

      {loading ? (
        <div className="space-y-3">
          <Skeleton className="h-20 w-full" />
          <Skeleton className="h-20 w-full" />
        </div>
      ) : data.items.length === 0 ? (
        <EmptyState
          icon={Inbox}
          title="No pending student requests."
          description="When students request you using your registered mentor email, their requests will appear here."
        />
      ) : (
        <div className="space-y-3">
          {data.items.map((req) => {
            const busy = processingId === req.requestId;
            return (
              <Card key={req.requestId} className="flex flex-wrap items-center justify-between gap-4">
                <div className="flex items-center gap-3 min-w-0">
                  <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-indigo-50 text-xs font-semibold text-indigo-700 dark:bg-indigo-500/15 dark:text-indigo-300">
                    {initials(req.studentName)}
                  </div>
                  <div className="min-w-0">
                    <p className="truncate text-sm font-semibold text-[var(--text-main)]">
                      {req.studentName || 'Student'}
                    </p>
                    <p className="truncate text-xs text-[var(--text-secondary)]">{req.studentEmail || '—'}</p>
                    <div className="mt-1 flex flex-wrap items-center gap-2 text-[11px] text-[var(--text-secondary)]">
                      <Badge tone="neutral">
                        <span className="font-mono">{req.leetcodeUsername}</span>
                      </Badge>
                      <span>Requested {formatDate(req.requestedAt)}</span>
                    </div>
                  </div>
                </div>
                <div className="flex items-center gap-2">
                  <Button
                    size="sm"
                    disabled={busy || processingId !== null}
                    onClick={() => handleAction(req.requestId, 'accept')}
                  >
                    {busy ? 'Processing...' : 'Accept'}
                  </Button>
                  <Button
                    variant="secondary"
                    size="sm"
                    disabled={busy || processingId !== null}
                    onClick={() => handleAction(req.requestId, 'reject')}
                  >
                    Reject
                  </Button>
                </div>
              </Card>
            );
          })}
        </div>
      )}

      {data.totalPages > 1 && (
        <div className="mt-4 flex items-center justify-end gap-2 text-xs">
          <Button variant="secondary" size="sm" disabled={page === 0} onClick={() => setPage((p) => Math.max(0, p - 1))}>
            Previous
          </Button>
          <span className="text-[var(--text-secondary)]">
            Page {data.page + 1} of {data.totalPages}
          </span>
          <Button variant="secondary" size="sm" disabled={page + 1 >= data.totalPages} onClick={() => setPage((p) => p + 1)}>
            Next
          </Button>
        </div>
      )}
    </MentorLayout>
  );
}
