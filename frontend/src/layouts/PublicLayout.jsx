import { Link } from 'react-router-dom';
import BrandLogo from '../components/common/BrandLogo';
import ThemeToggle from '../components/common/ThemeToggle';
import Button from '../components/ui/Button';
import { useAuth } from '../context/AuthContext';

export default function PublicLayout({ children }) {
  const { isAuthenticated, user } = useAuth();
  const workspacePath = user?.role === 'MENTOR' ? '/mentor/overview' : '/student/overview';

  return (
    <div className="min-h-screen bg-[var(--bg-main)] text-[var(--text-main)]">
      <header className="sticky top-0 z-30 border-b border-[var(--border-subtle)] bg-[var(--bg-surface)]/90 backdrop-blur">
        <div className="mx-auto flex h-14 max-w-6xl items-center justify-between gap-4 px-4 sm:px-6">
          <Link to="/" className="shrink-0">
            <BrandLogo />
          </Link>

          <nav className="hidden items-center gap-6 text-xs font-medium text-[var(--text-secondary)] md:flex">
            <a href="#features" className="hover:text-[var(--text-main)]">Features</a>
            <a href="#how-it-works" className="hover:text-[var(--text-main)]">How It Works</a>
            <a href="#students" className="hover:text-[var(--text-main)]">For Students</a>
            <a href="#mentors" className="hover:text-[var(--text-main)]">For Mentors</a>
          </nav>

          <div className="flex items-center gap-2">
            <ThemeToggle />
            {isAuthenticated ? (
              <Link to={workspacePath}>
                <Button size="sm">Open workspace</Button>
              </Link>
            ) : (
              <>
                <Link to="/login">
                  <Button variant="ghost" size="sm">Sign In</Button>
                </Link>
                <Link to="/register">
                  <Button size="sm">Get Started</Button>
                </Link>
              </>
            )}
          </div>
        </div>
      </header>

      {children}

      <footer className="border-t border-[var(--border-subtle)] bg-[var(--bg-surface)]">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-4 px-4 py-6 text-xs text-[var(--text-secondary)] sm:px-6">
          <BrandLogo showTagline />
          <p>Automated coding challenge delivery and mentor oversight for placement training.</p>
        </div>
      </footer>
    </div>
  );
}
