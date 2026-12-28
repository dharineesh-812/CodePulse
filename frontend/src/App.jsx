import { BrowserRouter, Link, Navigate, Route, Routes } from 'react-router-dom';
import { Code2, Mail, BarChart3, Users } from 'lucide-react';
import { AuthProvider, useAuth } from './context/AuthContext';
import RoleProtectedRoute from './components/RoleProtectedRoute';
import Login from './pages/auth/Login';
import Register from './pages/auth/Register';
import ProfileSetup from './pages/student/ProfileSetup';
import MyMentor from './pages/student/MyMentor';
import DailyChallenges from './pages/student/DailyChallenges';
import StudentRequests from './pages/mentor/StudentRequests';
import MyStudents from './pages/mentor/MyStudents';

function HomePage() {
  const { isAuthenticated, user } = useAuth();
  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-5xl items-center justify-between px-6 py-4">
          <div className="flex items-center gap-2">
            <Code2 className="h-5 w-5 text-slate-900" />
            <span className="text-base font-semibold tracking-tight text-slate-900">CodePulse</span>
          </div>
          <nav className="flex items-center gap-3">
            {isAuthenticated ? (
              <Link
                to={user?.role === 'MENTOR' ? '/mentor/requests' : '/student/onboarding'}
                className="rounded bg-slate-900 px-3 py-1.5 text-xs font-medium text-white hover:bg-slate-800"
              >
                Open workspace
              </Link>
            ) : (
              <>
                <Link
                  to="/login"
                  className="rounded border border-slate-300 px-3 py-1.5 text-xs font-medium text-slate-800 hover:bg-slate-50"
                >
                  Sign in
                </Link>
                <Link
                  to="/register"
                  className="rounded bg-slate-900 px-3 py-1.5 text-xs font-medium text-white hover:bg-slate-800"
                >
                  Register
                </Link>
              </>
            )}
          </nav>
        </div>
      </header>

      <main className="mx-auto max-w-5xl px-6 py-12">
        <h1 className="text-3xl font-semibold tracking-tight text-slate-900">
          Automated Coding Challenge Delivery &amp; Student Performance Monitoring
        </h1>
        <p className="mt-3 max-w-2xl text-sm leading-6 text-slate-600">
          Built for college placement training. Delivers separate daily LeetCode and GeeksforGeeks HTML emails,
          tracks student LeetCode progress, and enables mentor oversight through dashboards.
        </p>

        <section className="mt-10 grid gap-4 sm:grid-cols-3">
          <div className="rounded-lg border border-slate-200 bg-white p-5">
            <Mail className="h-5 w-5 text-slate-700" />
            <h2 className="mt-3 text-sm font-semibold text-slate-900">Daily Challenge Emails</h2>
            <p className="mt-1 text-xs leading-5 text-slate-600">
              Separate daily emails for LeetCode and GeeksforGeeks with clean problem formatting.
            </p>
          </div>
          <div className="rounded-lg border border-slate-200 bg-white p-5">
            <BarChart3 className="h-5 w-5 text-slate-700" />
            <h2 className="mt-3 text-sm font-semibold text-slate-900">Dashboard Analytics</h2>
            <p className="mt-1 text-xs leading-5 text-slate-600">
              Weekly and monthly LeetCode reports displayed exclusively inside student and mentor dashboards.
            </p>
          </div>
          <div className="rounded-lg border border-slate-200 bg-white p-5">
            <Users className="h-5 w-5 text-slate-700" />
            <h2 className="mt-3 text-sm font-semibold text-slate-900">Mentor Oversight</h2>
            <p className="mt-1 text-xs leading-5 text-slate-600">
              Students request mentors by email; mentors approve requests and review assigned student reports.
            </p>
          </div>
        </section>
      </main>
    </div>
  );
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/" element={<HomePage />} />
          <Route path="/login" element={<Login />} />
          <Route path="/register" element={<Register />} />
          <Route
            path="/student/onboarding"
            element={
              <RoleProtectedRoute allowedRoles={['STUDENT']}>
                <ProfileSetup />
              </RoleProtectedRoute>
            }
          />
          <Route
            path="/student/challenges"
            element={
              <RoleProtectedRoute allowedRoles={['STUDENT']}>
                <DailyChallenges />
              </RoleProtectedRoute>
            }
          />
          <Route
            path="/student/mentor"
            element={
              <RoleProtectedRoute allowedRoles={['STUDENT']}>
                <MyMentor />
              </RoleProtectedRoute>
            }
          />
          <Route
            path="/mentor/ready"
            element={<Navigate to="/mentor/requests" replace />}
          />
          <Route
            path="/mentor/requests"
            element={
              <RoleProtectedRoute allowedRoles={['MENTOR']}>
                <StudentRequests />
              </RoleProtectedRoute>
            }
          />
          <Route
            path="/mentor/students"
            element={
              <RoleProtectedRoute allowedRoles={['MENTOR']}>
                <MyStudents />
              </RoleProtectedRoute>
            }
          />
          <Route path="*" element={<HomePage />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}
