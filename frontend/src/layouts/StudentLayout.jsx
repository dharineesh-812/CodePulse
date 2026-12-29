import { useState } from 'react';
import { Code2, LayoutDashboard, Settings, Users } from 'lucide-react';
import Sidebar from '../components/dashboard/Sidebar';
import Topbar from '../components/dashboard/Topbar';

const STUDENT_ITEMS = [
  { to: '/student/overview', label: 'Overview', icon: LayoutDashboard },
  { to: '/student/challenges', label: 'Daily Challenges', icon: Code2 },
  { to: '/student/mentor', label: 'My Mentor', icon: Users },
  { to: '/student/settings', label: 'Settings', icon: Settings },
];

export default function StudentLayout({ title = 'Student Workspace', children }) {
  const [collapsed, setCollapsed] = useState(() => {
    try {
      return localStorage.getItem('codepulse-sidebar-collapsed') === 'true';
    } catch {
      return false;
    }
  });
  const [mobileOpen, setMobileOpen] = useState(false);

  function toggleCollapse() {
    setCollapsed((prev) => {
      const next = !prev;
      try {
        localStorage.setItem('codepulse-sidebar-collapsed', String(next));
      } catch {
        // Ignore storage errors
      }
      return next;
    });
  }

  return (
    <div className="flex min-h-screen bg-[var(--bg-main)] text-[var(--text-main)]">
      <Sidebar
        items={STUDENT_ITEMS}
        collapsed={collapsed}
        onToggleCollapse={toggleCollapse}
        mobileOpen={mobileOpen}
        onCloseMobile={() => setMobileOpen(false)}
      />
      <div className="flex min-w-0 flex-1 flex-col">
        <Topbar
          title={title}
          settingsPath="/student/settings"
          onOpenMobile={() => setMobileOpen(true)}
        />
        <main className="mx-auto w-full max-w-6xl flex-1 p-4 md:p-7">{children}</main>
      </div>
    </div>
  );
}
