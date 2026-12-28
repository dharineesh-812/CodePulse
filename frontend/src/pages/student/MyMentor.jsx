import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertCircle, CheckCircle2, Clock, RefreshCw, UserMinus, UserPlus, XCircle } from 'lucide-react';
import AppHeader from '../../components/AppHeader';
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
  const [overview, setOverview] = useState(null);
  const [loading, setLoading] = useState(true);
  const [needsProfile, setNeedsProfile] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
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
    setSuccess('');
    const trimmed = mentorEmail.trim();
    if (!trimmed || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(trimmed)) {
      setError('Please enter a valid registered mentor email address.');
      return;
    }
    setSubmitting(true);
    try {
      await requestMentor(trimmed);
      setMentorEmail('');
      setSuccess('Mentorship request sent and is awaiting approval.');
      await loadOverview();
    } catch (err) {
      setError(extractApiError(err, 'Could not send mentorship request.'));
    } finally {
      setSubmitting(false);
    }
  }

  async function handleCancelRequest(requestId) {
    setError('');
    setSuccess('');
    setSubmitting(true);
    try {
      await cancelMentorRequest(requestId);
      setSuccess('Pending mentorship request cancelled.');
      await loadOverview();
    } catch (err) {
      setError(extractApiError(err, 'Could not cancel request.'));
    } finally {
      setSubmitting(false);
    }
  }

  async function handleRemoveMentor() {
    setError('');
    setSuccess('');
    setSubmitting(true);
    try {
      await removeCurrentMentor();
      setConfirmRemove(false);
      setSuccess('Mentor removed. Their access to your future performance reports has been revoked.');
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
    <div className="min-h-screen bg-slate-50 text-slate-900">
      <AppHeader />
      <main className="mx-auto max-w-3xl px-6 py-10">
        <div className="rounded-lg border border-slate-200 bg-white p-6">
          <div className="flex items-start justify-between gap-4">
            <div>
              <h1 className="text-xl font-semibold text-slate-900">My Mentor</h1>
              <p className="mt-1 text-xs text-slate-600">
                Mentors are optional. When approved, your mentor can monitor your coding progress inside their dashboard.
                No mentorship emails are sent.
              </p>
            </div>
            <button
              type="button"
              onClick={loadOverview}
              disabled={loading || submitting}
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
            <p className="mt-6 text-sm text-slate-500">Loading mentorship status...</p>
          ) : needsProfile ? (
            <div className="mt-6 rounded border border-amber-200 bg-amber-50 p-4 text-xs text-amber-900">
              <p className="font-medium">Complete your student profile first</p>
              <p className="mt-1">You must configure your LeetCode username before requesting a mentor.</p>
              <Link
                to="/student/onboarding"
                className="mt-3 inline-block rounded bg-slate-900 px-3 py-1.5 font-medium text-white hover:bg-slate-800"
              >
                Go to Profile Setup
              </Link>
            </div>
          ) : activeMentor ? (
            <section className="mt-6 space-y-4">
              <div className="rounded border border-emerald-200 bg-emerald-50/50 p-4">
                <div className="flex items-center justify-between">
                  <span className="inline-flex items-center gap-1.5 text-xs font-medium text-emerald-800">
                    <CheckCircle2 className="h-4 w-4" />
                    Active mentorship
                  </span>
                  <span className="text-xs text-slate-600">
                    Assigned {formatDate(activeMentor.respondedAt)}
                  </span>
                </div>
                <p className="mt-3 text-base font-semibold text-slate-900">{activeMentor.mentorName}</p>
                <p className="text-xs text-slate-600">{activeMentor.mentorEmail}</p>
              </div>

              <div className="rounded border border-slate-200 bg-slate-50 p-4 text-xs text-slate-700">
                To switch to a different mentor, remove your current mentor first and then send a new request.
              </div>

              {!confirmRemove ? (
                <div className="flex flex-wrap gap-3">
                  <button
                    type="button"
                    disabled={submitting}
                    onClick={() => setConfirmRemove(true)}
                    className="inline-flex items-center gap-1.5 rounded border border-red-300 px-3 py-2 text-xs font-medium text-red-700 hover:bg-red-50 disabled:opacity-60"
                  >
                    <UserMinus className="h-4 w-4" />
                    Remove Mentor
                  </button>
                  <button
                    type="button"
                    disabled={submitting}
                    onClick={() => setConfirmRemove(true)}
                    className="rounded border border-slate-300 px-3 py-2 text-xs font-medium text-slate-800 hover:bg-slate-50 disabled:opacity-60"
                  >
                    Change Mentor
                  </button>
                </div>
              ) : (
                <div className="rounded border border-red-200 bg-red-50 p-4 text-xs text-red-900">
                  <p className="font-semibold">Confirm removing {activeMentor.mentorName}?</p>
                  <p className="mt-1 leading-5">
                    Removing your mentor immediately revokes their access to your performance reports. You can request
                    a new mentor immediately afterward.
                  </p>
                  <div className="mt-3 flex gap-2">
                    <button
                      type="button"
                      disabled={submitting}
                      onClick={handleRemoveMentor}
                      className="rounded bg-red-600 px-3 py-1.5 font-medium text-white hover:bg-red-700 disabled:opacity-60"
                    >
                      {submitting ? 'Removing...' : 'Confirm Remove'}
                    </button>
                    <button
                      type="button"
                      disabled={submitting}
                      onClick={() => setConfirmRemove(false)}
                      className="rounded border border-slate-300 bg-white px-3 py-1.5 font-medium text-slate-700 hover:bg-slate-50"
                    >
                      Keep Mentor
                    </button>
                  </div>
                </div>
              )}
            </section>
          ) : pendingRequest ? (
            <section className="mt-6 space-y-4">
              <div className="rounded border border-amber-200 bg-amber-50/60 p-4">
                <div className="flex items-center justify-between">
                  <span className="inline-flex items-center gap-1.5 text-xs font-medium text-amber-800">
                    <Clock className="h-4 w-4" />
                    Pending approval
                  </span>
                  <span className="text-xs text-slate-600">
                    Requested {formatDate(pendingRequest.requestedAt)}
                  </span>
                </div>
                <p className="mt-3 text-base font-semibold text-slate-900">{pendingRequest.mentorName}</p>
                <p className="text-xs text-slate-600">{pendingRequest.mentorEmail}</p>
                <p className="mt-2 text-xs text-slate-600">
                  Your mentor will see this request inside their dashboard. Cancel it if you want to request a different mentor.
                </p>
              </div>

              <button
                type="button"
                disabled={submitting}
                onClick={() => handleCancelRequest(pendingRequest.id)}
                className="inline-flex items-center gap-1.5 rounded border border-slate-300 px-3 py-2 text-xs font-medium text-slate-800 hover:bg-slate-50 disabled:opacity-60"
              >
                <XCircle className="h-4 w-4" />
                {submitting ? 'Cancelling...' : 'Cancel Request'}
              </button>
            </section>
          ) : (
            <section className="mt-6 space-y-4">
              {latestEnded && (
                <div className="rounded border border-slate-200 bg-slate-50 px-3 py-2.5 text-xs text-slate-700">
                  Previous request to <span className="font-medium">{latestEnded.mentorName}</span> ended with status{' '}
                  <span className="font-semibold">{latestEnded.status}</span>. You may send a new request below.
                </div>
              )}

              <div>
                <h2 className="text-base font-semibold text-slate-900">Choose Your Mentor</h2>
                <p className="mt-1 text-xs leading-5 text-slate-600">
                  Enter your mentor&apos;s registered email address. CodePulse verifies that the account is an active,
                  verified mentor and creates a pending request for them to approve inside their dashboard.
                </p>
              </div>

              <form onSubmit={handleSendRequest} noValidate className="space-y-3">
                <div>
                  <label htmlFor="mentorEmail" className="block text-xs font-medium text-slate-700">
                    Mentor email address
                  </label>
                  <input
                    id="mentorEmail"
                    type="email"
                    required
                    value={mentorEmail}
                    onChange={(e) => setMentorEmail(e.target.value)}
                    placeholder="mentor@example.com"
                    className="mt-1 w-full rounded border border-slate-300 px-3 py-2 text-sm text-slate-900 focus:border-slate-700 focus:outline-none"
                  />
                </div>
                <button
                  type="submit"
                  disabled={submitting}
                  className="inline-flex items-center gap-1.5 rounded bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-60"
                >
                  <UserPlus className="h-4 w-4" />
                  {submitting ? 'Sending...' : 'Send Request'}
                </button>
              </form>
            </section>
          )}
        </div>
      </main>
    </div>
  );
}
