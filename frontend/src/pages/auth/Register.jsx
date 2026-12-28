import { useState } from 'react';
import { Link } from 'react-router-dom';
import { CheckCircle2, Code2 } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { extractApiError } from '../../utils/authUtils';

export default function Register() {
  const { register } = useAuth();
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [successMessage, setSuccessMessage] = useState('');
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setError('');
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
    <div className="flex min-h-screen flex-col items-center justify-center bg-slate-50 px-4">
      <div className="w-full max-w-sm rounded-lg border border-slate-200 bg-white p-6">
        <div className="flex items-center gap-2">
          <Code2 className="h-5 w-5 text-slate-900" />
          <span className="text-base font-semibold text-slate-900">CodePulse</span>
        </div>
        <h1 className="mt-4 text-lg font-semibold text-slate-900">Student registration</h1>
        <p className="mt-1 text-xs text-slate-600">
          Public registration creates a student account. Mentor accounts are provisioned separately.
        </p>

        {successMessage ? (
          <div className="mt-4 rounded border border-emerald-200 bg-emerald-50 p-4 text-xs text-emerald-800">
            <div className="flex items-center gap-2 font-medium">
              <CheckCircle2 className="h-4 w-4" />
              Account created
            </div>
            <p className="mt-1 leading-5">{successMessage}</p>
            <Link
              to="/login"
              className="mt-3 inline-block rounded bg-slate-900 px-3 py-1.5 font-medium text-white hover:bg-slate-800"
            >
              Proceed to sign in
            </Link>
          </div>
        ) : (
          <>
            {error && (
              <div role="alert" className="mt-4 rounded border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-700">
                {error}
              </div>
            )}

            <form onSubmit={handleSubmit} className="mt-4 space-y-3">
              <div>
                <label htmlFor="name" className="block text-xs font-medium text-slate-700">
                  Full name
                </label>
                <input
                  id="name"
                  type="text"
                  required
                  minLength={2}
                  maxLength={120}
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  className="mt-1 w-full rounded border border-slate-300 px-3 py-2 text-sm text-slate-900 focus:border-slate-700 focus:outline-none"
                />
              </div>

              <div>
                <label htmlFor="email" className="block text-xs font-medium text-slate-700">
                  Email address
                </label>
                <input
                  id="email"
                  type="email"
                  required
                  autoComplete="email"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  className="mt-1 w-full rounded border border-slate-300 px-3 py-2 text-sm text-slate-900 focus:border-slate-700 focus:outline-none"
                />
              </div>

              <div>
                <label htmlFor="password" className="block text-xs font-medium text-slate-700">
                  Password
                </label>
                <input
                  id="password"
                  type="password"
                  required
                  minLength={8}
                  autoComplete="new-password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  className="mt-1 w-full rounded border border-slate-300 px-3 py-2 text-sm text-slate-900 focus:border-slate-700 focus:outline-none"
                />
                <p className="mt-1 text-[11px] text-slate-500">
                  At least 8 characters with uppercase, lowercase, and a digit.
                </p>
              </div>

              <button
                type="submit"
                disabled={submitting}
                className="w-full rounded bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-60"
              >
                {submitting ? 'Creating account...' : 'Create account'}
              </button>
            </form>

            <p className="mt-4 text-center text-xs text-slate-600">
              Already registered?{' '}
              <Link to="/login" className="font-medium text-slate-900 underline">
                Sign in
              </Link>
            </p>
          </>
        )}
      </div>
    </div>
  );
}
