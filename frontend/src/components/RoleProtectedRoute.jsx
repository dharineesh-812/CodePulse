import { Link } from 'react-router-dom';
import { ShieldAlert } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import ProtectedRoute from './ProtectedRoute';

function RoleCheck({ allowedRoles, children }) {
  const { user } = useAuth();

  if (!user || !allowedRoles.includes(user.role)) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-slate-50 px-6">
        <div className="w-full max-w-md rounded-lg border border-slate-200 bg-white p-6">
          <div className="flex items-center gap-2 text-slate-900">
            <ShieldAlert className="h-5 w-5 text-red-600" />
            <h1 className="text-base font-semibold">Access Restricted</h1>
          </div>
          <p className="mt-2 text-sm text-slate-600">
            Your account role does not have permission to view this page.
          </p>
          <Link
            to="/"
            className="mt-4 inline-block rounded border border-slate-300 px-3 py-1.5 text-sm font-medium text-slate-800 hover:bg-slate-50"
          >
            Return Home
          </Link>
        </div>
      </div>
    );
  }

  return children;
}

export default function RoleProtectedRoute({ allowedRoles, children }) {
  return (
    <ProtectedRoute>
      <RoleCheck allowedRoles={allowedRoles}>{children}</RoleCheck>
    </ProtectedRoute>
  );
}
