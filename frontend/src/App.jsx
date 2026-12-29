import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { ThemeProvider } from './context/ThemeContext';
import { ToastProvider } from './context/ToastContext';
import RoleProtectedRoute from './components/RoleProtectedRoute';
import LandingPage from './pages/LandingPage';
import Login from './pages/auth/Login';
import Register from './pages/auth/Register';
import UnsubscribePage from './pages/public/UnsubscribePage';
import StudentOverview from './pages/student/StudentOverview';
import ProfileSetup from './pages/student/ProfileSetup';
import DailyChallenges from './pages/student/DailyChallenges';
import MyMentor from './pages/student/MyMentor';
import MentorOverview from './pages/mentor/MentorOverview';
import StudentRequests from './pages/mentor/StudentRequests';
import MyStudents from './pages/mentor/MyStudents';
import MentorSettings from './pages/mentor/MentorSettings';

export default function App() {
  return (
    <ThemeProvider>
      <ToastProvider>
        <AuthProvider>
          <BrowserRouter>
            <Routes>
              <Route path="/" element={<LandingPage />} />
              <Route path="/login" element={<Login />} />
              <Route path="/register" element={<Register />} />
              <Route path="/unsubscribe" element={<UnsubscribePage />} />

              {/* Student routes */}
              <Route
                path="/student/overview"
                element={
                  <RoleProtectedRoute allowedRoles={['STUDENT']}>
                    <StudentOverview />
                  </RoleProtectedRoute>
                }
              />
              <Route
                path="/student/onboarding"
                element={
                  <RoleProtectedRoute allowedRoles={['STUDENT']}>
                    <ProfileSetup />
                  </RoleProtectedRoute>
                }
              />
              <Route
                path="/student/settings"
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

              {/* Mentor routes */}
              <Route path="/mentor/ready" element={<Navigate to="/mentor/overview" replace />} />
              <Route
                path="/mentor/overview"
                element={
                  <RoleProtectedRoute allowedRoles={['MENTOR']}>
                    <MentorOverview />
                  </RoleProtectedRoute>
                }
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
              <Route
                path="/mentor/settings"
                element={
                  <RoleProtectedRoute allowedRoles={['MENTOR']}>
                    <MentorSettings />
                  </RoleProtectedRoute>
                }
              />

              <Route path="*" element={<LandingPage />} />
            </Routes>
          </BrowserRouter>
        </AuthProvider>
      </ToastProvider>
    </ThemeProvider>
  );
}
