import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { CheckCircle2, MailX } from 'lucide-react';
import BrandLogo from '../../components/common/BrandLogo';
import ThemeToggle from '../../components/common/ThemeToggle';
import Button from '../../components/ui/Button';
import Card from '../../components/ui/Card';
import ErrorState from '../../components/ui/ErrorState';
import coreApi from '../../services/coreApi';
import { extractApiError } from '../../utils/authUtils';

export default function UnsubscribePage() {
  const [params] = useSearchParams();
  const token = params.get('token') || '';
  const [loading, setLoading] = useState(true);
  const [details, setDetails] = useState(null);
  const [confirmed, setConfirmed] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!token) {
      setError('Unsubscribe token is missing.');
      setLoading(false);
      return;
    }
    let active = true;
    coreApi
      .get('/api/subscriptions/unsubscribe', { params: { token } })
      .then((res) => {
        if (active) setDetails(res.data);
      })
      .catch((err) => {
        if (active) setError(extractApiError(err, 'Invalid or expired unsubscribe link.'));
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [token]);

  async function handleConfirm() {
    setError('');
    setSubmitting(true);
    try {
      const res = await coreApi.post('/api/subscriptions/unsubscribe', { token });
      setDetails(res.data);
      setConfirmed(true);
    } catch (err) {
      setError(extractApiError(err, 'Could not process unsubscribe request.'));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="flex min-h-screen flex-col bg-[var(--bg-main)] text-[var(--text-main)]">
      <header className="flex h-14 items-center justify-between border-b border-[var(--border-subtle)] bg-[var(--bg-surface)] px-6">
        <Link to="/">
          <BrandLogo />
        </Link>
        <ThemeToggle />
      </header>
      <main className="mx-auto flex w-full max-w-md flex-1 items-center px-4 py-12">
        <Card className="w-full">
          {loading ? (
            <p className="text-sm text-[var(--text-secondary)]">Checking unsubscribe link...</p>
          ) : error ? (
            <div className="space-y-4">
              <ErrorState message={error} />
              <Link to="/" className="inline-block">
                <Button variant="secondary" size="sm">Return home</Button>
              </Link>
            </div>
          ) : confirmed || details?.alreadyUnsubscribed ? (
            <div className="space-y-3">
              <div className="flex items-center gap-2 text-emerald-700 dark:text-emerald-400">
                <CheckCircle2 className="h-5 w-5" />
                <h1 className="text-base font-semibold">Unsubscribed</h1>
              </div>
              <p className="text-sm leading-6 text-[var(--text-secondary)]">
                Daily <span className="font-medium text-[var(--text-main)]">{details?.platform}</span> challenge emails
                are now disabled for your account. Your other platform subscription is unaffected.
              </p>
              <Link to="/login" className="inline-block pt-2">
                <Button variant="secondary" size="sm">Manage preferences</Button>
              </Link>
            </div>
          ) : (
            <div className="space-y-4">
              <div className="flex items-center gap-2 text-[var(--text-main)]">
                <MailX className="h-5 w-5 text-amber-500" />
                <h1 className="text-base font-semibold">Confirm unsubscribe</h1>
              </div>
              <p className="text-sm leading-6 text-[var(--text-secondary)]">
                Click below to stop receiving daily{' '}
                <span className="font-medium text-[var(--text-main)]">{details?.platform}</span>{' '}
                challenge emails. Confirming here prevents automated email scanners from unsubscribing you accidentally.
              </p>
              <Button variant="danger" onClick={handleConfirm} disabled={submitting} className="w-full">
                {submitting ? 'Updating...' : `Unsubscribe from ${details?.platform}`}
              </Button>
            </div>
          )}
        </Card>
      </main>
    </div>
  );
}
