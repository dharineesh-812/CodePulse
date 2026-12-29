import { useEffect, useState } from 'react';
import { Inbox, LayoutDashboard, Settings, Users } from 'lucide-react';
import Sidebar from '../components/dashboard/Sidebar';
import Topbar from '../components/dashboard/Topbar';
import { getMentorRequests } from '../services/mentorshipApi';

export default function MentorLayout({ title = 'Mentor Workspace', pendingCountOverride, children }) {
  const [collapsed, setCollapsed] = useState(() => {
    try {
      return localStorage.getItem('codepulse-sidebar-collapsed') === 'true';
    } catch {
      return false;
    }
  });
  const [mobileOpen, setMobileOpen] = useState(false);
  const [pendingCount, setPendingCount] = useState(0);

  useEffect(() => {
    if (typeof pendingCountOverride === 'number') {
      setPendingCount(pendingCountOverride);
      return undefined;
    }
    let active = true;
    getMentorRequests(0, 1)
      .then((res) => {
        if (active && typeof res?.totalElements === 'number') {
          setPendingCount(res.totalElements);
        }
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [pendingCountOverride]);

  const items = [
    { to: '/mentor/overview', label: 'Overview', icon: LayoutDashboard },
    { to: '/mentor/requests', label: 'Student Requests', icon: Inbox, badge: pendingCount },
    { to: '/mentor/students', label: 'My Students', icon: Users },
    { to: '/mentor/settings', label: 'Settings', icon: Settings },
  ];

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
        items={items}
        collapsed={collapsed}
        onToggleCollapse={toggleCollapse}
        mobileOpen={mobileOpen}
        onCloseMobile={() => setMobileOpen(false)}
      />
      <div className="flex min-w-0 flex-1 flex-col">
        <Topbar
          title={title}
          settingsPath="/mentor/settings"
          onOpenMobile={() => setMobileOpen(true)}
        />
        <main className="mx-auto w-full max-w-6xl flex-1 p-4 md:p-7">{children}</main>
      </div>
    </div>
  );
}
