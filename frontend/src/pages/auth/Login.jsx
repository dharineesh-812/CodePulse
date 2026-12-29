import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { Eye, EyeOff } from 'lucide-react';
import AuthLayout from '../../layouts/AuthLayout';
import Button from '../../components/ui/Button';
import Input from '../../components/ui/Input';
import ErrorState from '../../components/ui/ErrorState';
import authApi from '../../services/authApi';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { extractApiError } from '../../utils/authUtils';

export default function Login() {
  const { login } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const location = useLocation();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [forgotMode, setForgotMode] = useState(false);
  const [forgotSent, setForgotSent] = useState(false);
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const data = await login({ email, password });
      const from = location.state?.from?.pathname;
      if (from && from !== '/login') {
        navigate(from, { replace: true });
      } else if (data.user.role === 'MENTOR') {
        navigate('/mentor/overview', { replace: true });
      } else {
        navigate('/student/overview', { replace: true });
      }
    } catch (err) {
      setError(extractApiError(err, 'Invalid email or password.'));
    } finally {
      setSubmitting(false);
    }
  }

  async function handleForgotSubmit(event) {
    event.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      await authApi.post('/api/auth/forgot-password', { email }, { skipAuthHeader: true });
      setForgotSent(true);
      toast.success('If an account exists for that email, a reset link has been requested.');
    } catch (err) {
      setError(extractApiError(err, 'Could not submit password reset request.'));
    } finally {
      setSubmitting(false);
    }
  }

  if (forgotMode) {
    return (
      <AuthLayout
        title="Reset password"
        subtitle="Enter your registered email to receive a password reset link."
      >
        {error && (
          <div className="mb-4">
            <ErrorState message={error} />
          </div>
        )}
        {forgotSent ? (
          <div className="rounded-lg border border-emerald-200 bg-emerald-50 p-4 text-xs leading-5 text-emerald-800 dark:border-emerald-800 dark:bg-emerald-950/40 dark:text-emerald-300">
            If an account exists for <span className="font-medium">{email}</span>, a password reset link has been sent.
          </div>
        ) : (
          <form onSubmit={handleForgotSubmit} className="space-y-4">
            <Input
              id="reset-email"
              label="Email address"
              type="email"
              required
              autoComplete="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
            />
            <Button type="submit" className="w-full" disabled={submitting}>
              {submitting ? 'Sending...' : 'Send reset link'}
            </Button>
          </form>
        )}
        <button
          type="button"
          onClick={() => {
            setForgotMode(false);
            setForgotSent(false);
            setError('');
          }}
          className="mt-4 w-full text-center text-xs font-medium text-[#6366F1] hover:underline dark:text-[#818CF8]"
        >
          Back to sign in
        </button>
      </AuthLayout>
    );
  }

  return (
    <AuthLayout
      title="Sign in"
      subtitle="Access your CodePulse student or mentor workspace."
    >
      {error && (
        <div className="mb-4">
          <ErrorState message={error} />
        </div>
      )}

      <form onSubmit={handleSubmit} className="space-y-4">
        <Input
          id="email"
          label="Email address"
          type="email"
          required
          autoComplete="email"
          placeholder="you@example.com"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
        />

        <div>
          <div className="flex items-center justify-between">
            <label htmlFor="password" className="block text-xs font-medium text-[var(--text-main)]">
              Password
            </label>
            <button
              type="button"
              onClick={() => {
                setForgotMode(true);
                setError('');
              }}
              className="text-xs font-medium text-[#6366F1] hover:underline dark:text-[#818CF8]"
            >
              Forgot password?
            </button>
          </div>
          <div className="relative mt-1">
            <input
              id="password"
              type={showPassword ? 'text' : 'password'}
              required
              autoComplete="current-password"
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
        </div>

        <Button type="submit" className="w-full" disabled={submitting}>
          {submitting ? 'Signing in...' : 'Sign in'}
        </Button>
      </form>

      <p className="mt-5 text-center text-xs text-[var(--text-secondary)]">
        New student?{' '}
        <Link to="/register" className="font-medium text-[#6366F1] hover:underline dark:text-[#818CF8]">
          Create an account
        </Link>
      </p>
    </AuthLayout>
  );
}
