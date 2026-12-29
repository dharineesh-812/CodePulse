import { useEffect, useState } from 'react';
import { AlertCircle, CheckCircle2, ShieldCheck } from 'lucide-react';
import StudentLayout from '../../layouts/StudentLayout';
import PageHeader from '../../components/common/PageHeader';
import Card from '../../components/ui/Card';
import Button from '../../components/ui/Button';
import Badge from '../../components/ui/Badge';
import Skeleton from '../../components/ui/Skeleton';
import ErrorState from '../../components/ui/ErrorState';
import { useTheme } from '../../context/ThemeContext';
import { useToast } from '../../context/ToastContext';
import { useAuth } from '../../context/AuthContext';
import coreApi from '../../services/coreApi';
import { verifyLeetCodeUsername } from '../../services/leetcodeApi';
import { extractApiError } from '../../utils/authUtils';

export default function ProfileSetup() {
  const { user } = useAuth();
  const { theme, setTheme } = useTheme();
  const toast = useToast();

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
        if (err?.response?.status === 404 && err?.response?.data?.code === 'PROFILE_NOT_FOUND') {
          setHasProfile(false);
        } else {
          setError(extractApiError(err, 'Failed to load student profile.'));
        }
      })
      .finally(() => {
        if (active) setLoadingProfile(false);
      });
    return () => {
      active = false;
    };
  }, []);

  async function handleSubmit(event) {
    event.preventDefault();
    setError('');
    setSaving(true);
    try {
      const payload = { leetcodeUsername, leetcodeEmailEnabled, gfgEmailEnabled };
      const res = hasProfile
        ? await coreApi.patch('/api/student/profile', payload)
        : await coreApi.post('/api/student/profile', payload);

      const wasCreated = !hasProfile;
      setHasProfile(true);
      setLeetcodeUsername(res.data.leetcodeUsername);
      setLeetcodeEmailEnabled(Boolean(res.data.leetcodeEmailEnabled));
      setGfgEmailEnabled(Boolean(res.data.gfgEmailEnabled));
      setLeetcodeUsernameVerified(Boolean(res.data.leetcodeUsernameVerified));
      setVerificationStatus(res.data.leetcodeVerificationStatus || 'UNVERIFIED');
      setVerifiedAt(res.data.leetcodeVerifiedAt || null);
      setVerificationMessage('');
      toast.success(wasCreated ? 'Student profile created.' : 'Settings saved.');
    } catch (err) {
      setError(extractApiError(err, 'Could not save student profile.'));
    } finally {
      setSaving(false);
    }
  }

  async function handleVerifyUsername() {
    setError('');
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
      if (result.status === 'FOUND') toast.success('Public LeetCode profile found.');
      else if (result.status === 'UNAVAILABLE') toast.error('LeetCode verification temporarily unavailable.');
    } catch (err) {
      setError(extractApiError(err, 'Could not verify LeetCode username.'));
    } finally {
      setVerifying(false);
    }
  }

  return (
    <StudentLayout title="Settings">
      <PageHeader
        title={hasProfile ? 'Settings & Preferences' : 'Complete Student Onboarding'}
        description="Manage your LeetCode handle, independent daily challenge email subscriptions, and appearance. Performance reports remain dashboard-only."
      />

      {!emailVerified && (
        <div className="mb-4 flex items-start gap-2 rounded-lg border border-amber-200 bg-amber-50 px-4 py-3 text-xs text-amber-900 dark:border-amber-700/60 dark:bg-amber-950/40 dark:text-amber-200">
          <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
          <span>
            Your email address is not verified yet. Verify your email before enabling daily challenge subscriptions.
          </span>
        </div>
      )}

      {error && (
        <div className="mb-4">
          <ErrorState message={error} />
        </div>
      )}

      <div className="space-y-6">
        <Card>
          <h2 className="text-sm font-semibold text-[var(--text-main)]">Profile &amp; Email Preferences</h2>
          {loadingProfile ? (
            <div className="mt-4 space-y-3">
              <Skeleton className="h-10 w-full" />
              <Skeleton className="h-16 w-full" />
            </div>
          ) : (
            <form onSubmit={handleSubmit} className="mt-4 space-y-5 max-w-xl">
              <div>
                <label htmlFor="leetcodeUsername" className="block text-xs font-medium text-[var(--text-main)]">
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
                    className="min-w-[200px] flex-1 rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-surface)] px-3 py-2 text-sm text-[var(--text-main)] focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/30"
                  />
                  {hasProfile && (
                    <Button variant="secondary" disabled={verifying || saving} onClick={handleVerifyUsername}>
                      <ShieldCheck className="h-4 w-4" />
                      {verifying ? 'Checking...' : verificationStatus === 'UNAVAILABLE' ? 'Retry verification' : 'Verify username'}
                    </Button>
                  )}
                </div>
                <div className="mt-2 flex flex-wrap items-center gap-2 text-[11px] text-[var(--text-secondary)]">
                  <Badge tone={verificationStatus === 'FOUND' ? 'success' : verificationStatus === 'NOT_FOUND' ? 'danger' : 'neutral'}>
                    {verificationStatus === 'FOUND'
                      ? 'Public profile found'
                      : verificationStatus === 'NOT_FOUND'
                      ? 'Profile not found'
                      : verificationStatus === 'UNAVAILABLE'
                      ? 'Unavailable'
                      : leetcodeUsernameVerified
                      ? 'Verified'
                      : 'Unverified'}
                  </Badge>
                  {verifiedAt && <span>Last checked {new Date(verifiedAt).toLocaleString('en-IN')}</span>}
                </div>
                {verificationMessage && (
                  <p className="mt-1 text-[11px] text-[var(--text-secondary)]">{verificationMessage}</p>
                )}
              </div>

              <div className="space-y-3 border-t border-[var(--border-subtle)] pt-4">
                <p className="text-xs font-medium text-[var(--text-main)]">Daily Challenge Email Subscriptions</p>

                <label className="flex items-start gap-2.5 text-sm text-[var(--text-main)]">
                  <input
                    type="checkbox"
                    checked={leetcodeEmailEnabled}
                    disabled={!emailVerified && !leetcodeEmailEnabled}
                    onChange={(e) => setLeetcodeEmailEnabled(e.target.checked)}
                    className="mt-1 h-4 w-4 rounded border-slate-300 text-[#6366F1] focus:ring-indigo-500"
                  />
                  <span>
                    <span className="font-medium">LeetCode daily challenge email</span>
                    <span className="block text-xs text-[var(--text-secondary)]">
                      Sent separately at 7:00 AM IST when scheduling is enabled.
                    </span>
                  </span>
                </label>

                <label className="flex items-start gap-2.5 text-sm text-[var(--text-main)]">
                  <input
                    type="checkbox"
                    checked={gfgEmailEnabled}
                    disabled={!emailVerified && !gfgEmailEnabled}
                    onChange={(e) => setGfgEmailEnabled(e.target.checked)}
                    className="mt-1 h-4 w-4 rounded border-slate-300 text-[#6366F1] focus:ring-indigo-500"
                  />
                  <span>
                    <span className="font-medium">GeeksforGeeks Problem of the Day email</span>
                    <span className="block text-xs text-[var(--text-secondary)]">
                      Sent independently of LeetCode emails.
                    </span>
                  </span>
                </label>
              </div>

              <Button type="submit" disabled={saving}>
                {saving ? 'Saving...' : hasProfile ? 'Save preferences' : 'Create profile'}
              </Button>
            </form>
          )}
        </Card>

        <Card>
          <h2 className="text-sm font-semibold text-[var(--text-main)]">Appearance</h2>
          <p className="mt-1 text-xs text-[var(--text-secondary)]">Choose how CodePulse looks on this device.</p>
          <div className="mt-3 flex flex-wrap gap-2">
            {['light', 'dark', 'system'].map((option) => (
              <Button
                key={option}
                variant={theme === option ? 'primary' : 'secondary'}
                size="sm"
                onClick={() => setTheme(option)}
                className="capitalize"
              >
                {theme === option && <CheckCircle2 className="h-3.5 w-3.5" />}
                {option}
              </Button>
            ))}
          </div>
        </Card>
      </div>
    </StudentLayout>
  );
}
