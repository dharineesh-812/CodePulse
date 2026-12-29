import { useState } from 'react';
import { Link } from 'react-router-dom';
import { CheckCircle2, Eye, EyeOff } from 'lucide-react';
import AuthLayout from '../../layouts/AuthLayout';
import Button from '../../components/ui/Button';
import Input from '../../components/ui/Input';
import ErrorState from '../../components/ui/ErrorState';
import { useAuth } from '../../context/AuthContext';
import { extractApiError } from '../../utils/authUtils';

export default function Register() {
  const { register } = useAuth();
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState('');
  const [successMessage, setSuccessMessage] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const hasMinLength = password.length >= 8;
  const hasCaseAndDigit = /[a-z]/.test(password) && /[A-Z]/.test(password) && /\d/.test(password);

  async function handleSubmit(event) {
    event.preventDefault();
    setError('');
    if (password !== confirmPassword) {
      setError('Passwords do not match.');
      return;
    }
    setSubmitting(true);
    try {
      const data = await register({ name, email, password });
      setSuccessMessage(
        data.message || 'Registration successful. Please verify your email address before signing in.'
      );
    } catch (err) {
      setError(extractApiError(err, 'Could not complete registration.'));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <AuthLayout
      title="Create student account"
      subtitle="Public registration creates a student account. Mentor accounts are provisioned separately."
    >
      {successMessage ? (
        <div className="rounded-xl border border-emerald-200 bg-emerald-50 p-5 text-xs text-emerald-900 dark:border-emerald-800 dark:bg-emerald-950/40 dark:text-emerald-200">
          <div className="flex items-center gap-2 text-sm font-semibold">
            <CheckCircle2 className="h-4 w-4" />
            Account created
          </div>
          <p className="mt-2 leading-5">{successMessage}</p>
          <Link to="/login" className="mt-4 inline-block">
            <Button size="sm">Proceed to sign in</Button>
          </Link>
        </div>
      ) : (
        <>
          {error && (
            <div className="mb-4">
              <ErrorState message={error} />
            </div>
          )}

          <form onSubmit={handleSubmit} className="space-y-4">
            <Input
              id="name"
              label="Full name"
              type="text"
              required
              minLength={2}
              maxLength={120}
              value={name}
              onChange={(e) => setName(e.target.value)}
            />
            <Input
              id="email"
              label="Email address"
              type="email"
              required
              autoComplete="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
            />
            <div>
              <label htmlFor="password" className="block text-xs font-medium text-[var(--text-main)]">
                Password
              </label>
              <div className="relative mt-1">
                <input
                  id="password"
                  type={showPassword ? 'text' : 'password'}
                  required
                  minLength={8}
                  autoComplete="new-password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-surface)] px-3 py-2 pr-10 text-sm text-[var(--text-main)] focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/30"
                />
                <button
                  type="button"
                  onClick={() => setShowPassword((v) => !v)}
                  aria-label={showPassword ? 'Hide password' : 'Show password'}
                  className="absolute right-2.5 top-2 text-[var(--text-secondary)] hover:text-[var(--text-main)]"
                >
                  {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                </button>
              </div>
              <div className="mt-1.5 flex flex-wrap gap-3 text-[11px]">
                <span className={hasMinLength ? 'text-emerald-600 dark:text-emerald-400' : 'text-[var(--text-secondary)]'}>
                  {hasMinLength ? '✓' : '•'} 8+ characters
                </span>
                <span className={hasCaseAndDigit ? 'text-emerald-600 dark:text-emerald-400' : 'text-[var(--text-secondary)]'}>
                  {hasCaseAndDigit ? '✓' : '•'} Upper, lower &amp; digit
                </span>
              </div>
            </div>

            <Input
              id="confirmPassword"
              label="Confirm password"
              type={showPassword ? 'text' : 'password'}
              required
              autoComplete="new-password"
              value={confirmPassword}
              onChange={(e) => setConfirmPassword(e.target.value)}
            />

            <Button type="submit" className="w-full" disabled={submitting}>
              {submitting ? 'Creating account...' : 'Create account'}
            </Button>
          </form>

          <p className="mt-5 text-center text-xs text-[var(--text-secondary)]">
            Already registered?{' '}
            <Link to="/login" className="font-medium text-[#6366F1] hover:underline dark:text-[#818CF8]">
              Sign in
            </Link>
          </p>
        </>
      )}
    </AuthLayout>
  );
}
