import { useEffect, useState } from 'react';
import { AlertCircle, CheckCircle2, ShieldCheck } from 'lucide-react';
import AppHeader from '../../components/AppHeader';
import coreApi from '../../services/coreApi';
import { verifyLeetCodeUsername } from '../../services/leetcodeApi';
import { useAuth } from '../../context/AuthContext';
import { extractApiError } from '../../utils/authUtils';

export default function ProfileSetup() {
  const { user } = useAuth();

  const [hasProfile, setHasProfile] = useState(false);
  const [loadingProfile, setLoadingProfile] = useState(true);
  const [leetcodeUsername, setLeetcodeUsername] = useState('');
  const [leetcodeEmailEnabled, setLeetcodeEmailEnabled] = useState(false);
  const [gfgEmailEnabled, setGfgEmailEnabled] = useState(false);
  const [leetcodeUsernameVerified, setLeetcodeUsernameVerified] = useState(false);
  const [verificationStatus, setVerificationStatus] = useState('UNVERIFIED');
  const [verifiedAt, setVerifiedAt] = useState(null);
  const [verificationMessage, setVerificationMessage] = useState('');
  const [verifying, setVerifying] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [saving, setSaving] = useState(false);

  const emailVerified = Boolean(user?.emailVerified);

  useEffect(() => {
    let active = true;
    coreApi
      .get('/api/student/profile')
      .then((res) => {
        if (!active) return;
        const p = res.data;
        setHasProfile(true);
        setLeetcodeUsername(p.leetcodeUsername || '');
        setLeetcodeEmailEnabled(Boolean(p.leetcodeEmailEnabled));
        setGfgEmailEnabled(Boolean(p.gfgEmailEnabled));
        setLeetcodeUsernameVerified(Boolean(p.leetcodeUsernameVerified));
        setVerificationStatus(p.leetcodeVerificationStatus || 'UNVERIFIED');
        setVerifiedAt(p.leetcodeVerifiedAt || null);
      })
      .catch((err) => {
        if (!active) return;
        const code = err?.response?.data?.code;
        if (err?.response?.status === 404 && code === 'PROFILE_NOT_FOUND') {
          setHasProfile(false);
        } else {
          setError(extractApiError(err, 'Failed to load student profile.'));
        }
      })
      .finally(() => {
        if (active) setLoadingProfile(false);
      });
    async function handleVerifyUsername() {
    setError('');
    setSuccess('');
    setVerificationMessage('');
    setVerifying(true);
    try {
      const result = await verifyLeetCodeUsername();
      setVerificationStatus(result.status);
      setLeetcodeUsernameVerified(Boolean(result.publicProfileExists));
      if (result.status !== 'UNAVAILABLE') {
        setVerifiedAt(result.checkedAt);
      }
      setVerificationMessage(result.message);
    } catch (err) {
      setError(extractApiError(err, 'Could not verify LeetCode username.'));
    } finally {
      setVerifying(false);
    }
  }

  return () => {
      active = false;
    };
  }, []);

  async function handleSubmit(event) {
    event.preventDefault();
    setError('');
    setSuccess('');
    setSaving(true);
    try {
      const payload = {
        leetcodeUsername,
        leetcodeEmailEnabled,
        gfgEmailEnabled,
      };
      const res = hasProfile
        ? await coreApi.patch('/api/student/profile', payload)
        : await coreApi.post('/api/student/profile', payload);

      setHasProfile(true);
      setLeetcodeUsername(res.data.leetcodeUsername);
      setLeetcodeEmailEnabled(Boolean(res.data.leetcodeEmailEnabled));
      setGfgEmailEnabled(Boolean(res.data.gfgEmailEnabled));
      setLeetcodeUsernameVerified(Boolean(res.data.leetcodeUsernameVerified));
      setVerificationStatus(res.data.leetcodeVerificationStatus || 'UNVERIFIED');
      setVerifiedAt(res.data.leetcodeVerifiedAt || null);
      setVerificationMessage('');
      setSuccess(hasProfile ? 'Profile updated.' : 'Student profile created.');
    } catch (err) {
      setError(extractApiError(err, 'Could not save student profile.'));
    } finally {
      setSaving(false);
    }
  }

  async function handleVerifyUsername() {
    setError('');
    setSuccess('');
    setVerificationMessage('');
    setVerifying(true);
    try {
      const result = await verifyLeetCodeUsername();
      setVerificationStatus(result.status);
      setLeetcodeUsernameVerified(Boolean(result.publicProfileExists));
      if (result.status !== 'UNAVAILABLE') {
        setVerifiedAt(result.checkedAt);
      }
      setVerificationMessage(result.message);
    } catch (err) {
      setError(extractApiError(err, 'Could not verify LeetCode username.'));
    } finally {
      setVerifying(false);
    }
  }

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      <AppHeader />

      <main className="mx-auto max-w-3xl px-6 py-10">
        <div className="rounded-lg border border-slate-200 bg-white p-6">
          <h1 className="text-xl font-semibold text-slate-900">
            {hasProfile ? 'Student Profile & Preferences' : 'Complete Student Onboarding'}
          </h1>
          <p className="mt-1 text-xs text-slate-600">
            Configure your LeetCode username and separate daily question email preferences.
            Performance reports are shown exclusively in dashboards (never emailed).
          </p>

          {!emailVerified && (
            <div className="mt-4 flex items-start gap-2 rounded border border-amber-200 bg-amber-50 px-3 py-2.5 text-xs text-amber-800">
              <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
              <div>
                Your email address is not verified yet. Daily challenge email subscriptions cannot be
                enabled until your email is verified.
              </div>
            </div>
          )}

          {error && (
            <div role="alert" className="mt-4 rounded border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-700">
              {error}
            </div>
          )}

          {success && (
            <div className="mt-4 flex items-center gap-2 rounded border border-emerald-200 bg-emerald-50 px-3 py-2 text-xs text-emerald-800">
              <CheckCircle2 className="h-4 w-4" />
              {success}
            </div>
          )}

          {loadingProfile ? (
            <p className="mt-6 text-sm text-slate-500">Loading profile...</p>
          ) : (
            <form onSubmit={handleSubmit} className="mt-6 space-y-5">
              <div>
                <label htmlFor="leetcodeUsername" className="block text-xs font-medium text-slate-700">
                  LeetCode Username
                </label>
                <div className="mt-1 flex flex-wrap gap-2">
                  <input
                    id="leetcodeUsername"
                    type="text"
                    required
                    pattern="^[A-Za-z0-9_-]{3,40}$"
                    value={leetcodeUsername}
                    onChange={(e) => setLeetcodeUsername(e.target.value)}
                    placeholder="student_leetcode"
                    className="flex-1 min-w-[200px] rounded border border-slate-300 px-3 py-2 text-sm text-slate-900 focus:border-slate-700 focus:outline-none"
                  />
                  {hasProfile && (
                    <button
                      type="button"
                      disabled={verifying || saving}
                      onClick={handleVerifyUsername}
                      className="inline-flex items-center gap-1.5 rounded border border-slate-300 px-3 py-2 text-xs font-medium text-slate-800 hover:bg-slate-50 disabled:opacity-60"
                    >
                      <ShieldCheck className="h-4 w-4" />
                      {verifying ? 'Checking...' : verificationStatus === 'UNAVAILABLE' ? 'Retry verification' : 'Verify username'}
                    </button>
                  )}
                </div>
                <p className="mt-1 text-[11px] text-slate-500">
                  Public profile status:{' '}
                  <span className="font-medium text-slate-700">
                    {verificationStatus === 'FOUND'
                      ? 'Public profile found (existence does not prove account ownership)'
                      : verificationStatus === 'NOT_FOUND'
                      ? 'Profile not found'
                      : verificationStatus === 'UNAVAILABLE'
                      ? 'Verification unavailable — please retry'
                      : leetcodeUsernameVerified
                      ? 'Verified'
                      : 'Not verified yet'}
                  </span>
                  {verifiedAt && ` · Last checked ${new Date(verifiedAt).toLocaleString('en-IN')}`}
                </p>
                {verificationMessage && (
                  <p className="mt-1 text-[11px] text-slate-600">{verificationMessage}</p>
                )}
              </div>

              <div className="space-y-3 border-t border-slate-100 pt-4">
                <p className="text-xs font-medium text-slate-700">Daily Question Email Preferences</p>

                <label className="flex items-start gap-2.5 text-sm text-slate-800">
                  <input
                    type="checkbox"
                    checked={leetcodeEmailEnabled}
                    disabled={!emailVerified && !leetcodeEmailEnabled}
                    onChange={(e) => setLeetcodeEmailEnabled(e.target.checked)}
                    className="mt-1 h-4 w-4 rounded border-slate-300"
                  />
                  <span>
                    <span className="font-medium">LeetCode daily challenge email</span>
                    <span className="block text-xs text-slate-500">
                      Separate HTML email delivered daily once Phase 6 scheduling is active.
                    </span>
                  </span>
                </label>

                <label className="flex items-start gap-2.5 text-sm text-slate-800">
                  <input
                    type="checkbox"
                    checked={gfgEmailEnabled}
                    disabled={!emailVerified && !gfgEmailEnabled}
                    onChange={(e) => setGfgEmailEnabled(e.target.checked)}
                    className="mt-1 h-4 w-4 rounded border-slate-300"
                  />
                  <span>
                    <span className="font-medium">GeeksforGeeks daily challenge email</span>
                    <span className="block text-xs text-slate-500">
                      Separate HTML email for GeeksforGeeks Problem of the Day.
                    </span>
                  </span>
                </label>
              </div>

              <button
                type="submit"
                disabled={saving}
                className="rounded bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-60"
              >
                {saving ? 'Saving...' : hasProfile ? 'Save preferences' : 'Create profile'}
              </button>
            </form>
          )}
        </div>
      </main>
    </div>
  );
}
