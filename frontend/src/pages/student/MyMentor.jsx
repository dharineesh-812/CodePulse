import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { CheckCircle2, Clock, RefreshCw, UserMinus, UserPlus, XCircle } from 'lucide-react';
import StudentLayout from '../../layouts/StudentLayout';
import PageHeader from '../../components/common/PageHeader';
import ConfirmDialog from '../../components/common/ConfirmDialog';
import Card from '../../components/ui/Card';
import Badge from '../../components/ui/Badge';
import Button from '../../components/ui/Button';
import Input from '../../components/ui/Input';
import Skeleton from '../../components/ui/Skeleton';
import ErrorState from '../../components/ui/ErrorState';
import { useToast } from '../../context/ToastContext';
import {
  cancelMentorRequest,
  getStudentMentor,
  removeCurrentMentor,
  requestMentor,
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

export default function MyMentor() {
  const toast = useToast();
  const [overview, setOverview] = useState(null);
  const [loading, setLoading] = useState(true);
  const [needsProfile, setNeedsProfile] = useState(false);
  const [error, setError] = useState('');
  const [mentorEmail, setMentorEmail] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [confirmRemove, setConfirmRemove] = useState(false);

  const loadOverview = useCallback(async () => {
    setLoading(true);
    setError('');
    setNeedsProfile(false);
    try {
      const data = await getStudentMentor();
      setOverview(data);
    } catch (err) {
      if (err?.response?.status === 404 && err?.response?.data?.code === 'PROFILE_NOT_FOUND') {
        setNeedsProfile(true);
      } else {
        setError(extractApiError(err, 'Unable to load mentor details.'));
      }
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadOverview();
  }, [loadOverview]);

  async function handleSendRequest(event) {
    event.preventDefault();
    setError('');
    const trimmed = mentorEmail.trim();
    if (!trimmed || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(trimmed)) {
      setError('Please enter a valid registered mentor email address.');
      return;
    }
    setSubmitting(true);
    try {
      await requestMentor(trimmed);
      setMentorEmail('');
      toast.success('Mentorship request sent and awaiting approval.');
      await loadOverview();
    } catch (err) {
      setError(extractApiError(err, 'Could not send mentorship request.'));
    } finally {
      setSubmitting(false);
    }
  }

  async function handleCancelRequest(requestId) {
    setError('');
    setSubmitting(true);
    try {
      await cancelMentorRequest(requestId);
      toast.success('Pending mentorship request cancelled.');
      await loadOverview();
    } catch (err) {
      setError(extractApiError(err, 'Could not cancel request.'));
    } finally {
      setSubmitting(false);
    }
  }

  async function handleRemoveMentor() {
    setError('');
    setSubmitting(true);
    try {
      await removeCurrentMentor();
      setConfirmRemove(false);
      toast.success('Mentor removed. Access to your performance reports is revoked.');
      await loadOverview();
    } catch (err) {
      setError(extractApiError(err, 'Could not remove mentor.'));
    } finally {
      setSubmitting(false);
    }
  }

  const activeMentor = overview?.activeMentor;
  const pendingRequest = overview?.pendingRequest;
  const latestEnded = overview?.latestEndedRequest;

  return (
    <StudentLayout title="My Mentor">
      <PageHeader
        title="My Mentor"
        description="Mentors are optional. Once approved, your mentor can monitor your coding progress inside their dashboard. No mentorship emails are sent."
        actions={
          <Button variant="secondary" size="sm" onClick={loadOverview} disabled={loading || submitting}>
            <RefreshCw className="h-3.5 w-3.5" />
            Refresh
          </Button>
        }
      />

      {error && (
        <div className="mb-4">
          <ErrorState message={error} onRetry={loadOverview} />
        </div>
      )}

      <Card>
        {loading ? (
          <div className="space-y-3">
            <Skeleton className="h-6 w-48" />
            <Skeleton className="h-16 w-full" />
          </div>
        ) : needsProfile ? (
          <div className="rounded-lg border border-amber-200 bg-amber-50 p-4 text-xs text-amber-900 dark:border-amber-700/60 dark:bg-amber-950/40 dark:text-amber-200">
            <p className="font-semibold">Complete your student profile first</p>
            <p className="mt-1">Configure your LeetCode username before requesting a mentor.</p>
            <Link to="/student/settings" className="mt-3 inline-block">
              <Button size="sm">Go to Settings</Button>
            </Link>
          </div>
        ) : activeMentor ? (
          <div className="space-y-5">
            <div className="flex flex-wrap items-start justify-between gap-4 rounded-lg border border-emerald-200 bg-emerald-50/50 p-4 dark:border-emerald-800/70 dark:bg-emerald-950/30">
              <div>
                <Badge tone="success">
                  <CheckCircle2 className="h-3 w-3" />
                  Active mentorship
                </Badge>
                <p className="mt-3 text-lg font-semibold text-[var(--text-main)]">{activeMentor.mentorName}</p>
                <p className="text-xs text-[var(--text-secondary)]">{activeMentor.mentorEmail}</p>
              </div>
              <span className="text-xs text-[var(--text-secondary)]">
                Assigned {formatDate(activeMentor.respondedAt)}
              </span>
            </div>

            <p className="text-xs leading-5 text-[var(--text-secondary)]">
              Removing your mentor immediately revokes their access to your future performance reports.
              To switch mentors, remove your current mentor first and then send a new request.
            </p>

            <div className="flex flex-wrap gap-2">
              <Button variant="danger" size="sm" disabled={submitting} onClick={() => setConfirmRemove(true)}>
                <UserMinus className="h-4 w-4" />
                Remove Mentor
              </Button>
              <Button variant="secondary" size="sm" disabled={submitting} onClick={() => setConfirmRemove(true)}>
                Change Mentor
              </Button>
            </div>
          </div>
        ) : pendingRequest ? (
          <div className="space-y-5">
            <div className="flex flex-wrap items-start justify-between gap-4 rounded-lg border border-amber-200 bg-amber-50/60 p-4 dark:border-amber-700/60 dark:bg-amber-950/30">
              <div>
                <Badge tone="warning">
                  <Clock className="h-3 w-3" />
                  Pending approval
                </Badge>
                <p className="mt-3 text-lg font-semibold text-[var(--text-main)]">{pendingRequest.mentorName}</p>
                <p className="text-xs text-[var(--text-secondary)]">{pendingRequest.mentorEmail}</p>
              </div>
              <span className="text-xs text-[var(--text-secondary)]">
                Requested {formatDate(pendingRequest.requestedAt)}
              </span>
            </div>

            <Button
              variant="secondary"
              size="sm"
              disabled={submitting}
              onClick={() => handleCancelRequest(pendingRequest.id)}
            >
              <XCircle className="h-4 w-4" />
              {submitting ? 'Cancelling...' : 'Cancel Request'}
            </Button>
          </div>
        ) : (
          <div className="space-y-4 max-w-lg">
            {latestEnded && (
              <div className="rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-main)] px-3 py-2.5 text-xs text-[var(--text-secondary)]">
                Previous request to <span className="font-medium text-[var(--text-main)]">{latestEnded.mentorName}</span> ended with status{' '}
                <span className="font-semibold text-[var(--text-main)]">{latestEnded.status}</span>.
              </div>
            )}

            <div>
              <h2 className="text-base font-semibold text-[var(--text-main)]">Choose Your Mentor</h2>
              <p className="mt-1 text-xs leading-5 text-[var(--text-secondary)]">
                Enter your mentor&apos;s registered email address. CodePulse verifies that the account is an
                active, verified mentor and creates a pending request for approval inside their dashboard.
              </p>
            </div>

            <form onSubmit={handleSendRequest} noValidate className="space-y-3">
              <Input
                id="mentorEmail"
                label="Mentor email address"
                type="email"
                required
                placeholder="mentor@example.com"
                value={mentorEmail}
                onChange={(e) => setMentorEmail(e.target.value)}
              />
              <Button type="submit" disabled={submitting}>
                <UserPlus className="h-4 w-4" />
                {submitting ? 'Sending...' : 'Send Request'}
              </Button>
            </form>
          </div>
        )}
      </Card>

      <ConfirmDialog
        open={confirmRemove}
        title={`Remove ${activeMentor?.mentorName || 'mentor'}?`}
        description="Removing your mentor immediately revokes their access to your performance reports. You can send a new request to another mentor right afterward."
        confirmLabel="Confirm Remove"
        cancelLabel="Keep Mentor"
        loading={submitting}
        onConfirm={handleRemoveMentor}
        onCancel={() => setConfirmRemove(false)}
      />
    </StudentLayout>
  );
}
