import { CheckCircle2 } from 'lucide-react';
import MentorLayout from '../../layouts/MentorLayout';
import PageHeader from '../../components/common/PageHeader';
import Card from '../../components/ui/Card';
import Button from '../../components/ui/Button';
import { useAuth } from '../../context/AuthContext';
import { useTheme } from '../../context/ThemeContext';

export default function MentorSettings() {
  const { user } = useAuth();
  const { theme, setTheme } = useTheme();

  return (
    <MentorLayout title="Settings">
      <PageHeader title="Settings" description="Manage your mentor account preferences and appearance." />
      <div className="space-y-6">
        <Card>
          <h2 className="text-sm font-semibold text-[var(--text-main)]">Account Information</h2>
          <dl className="mt-3 space-y-2 text-xs">
            <div className="flex gap-4">
              <dt className="w-24 text-[var(--text-secondary)]">Name</dt>
              <dd className="font-medium text-[var(--text-main)]">{user?.name || '—'}</dd>
            </div>
            <div className="flex gap-4">
              <dt className="w-24 text-[var(--text-secondary)]">Email</dt>
              <dd className="font-medium text-[var(--text-main)]">{user?.email || '—'}</dd>
            </div>
            <div className="flex gap-4">
              <dt className="w-24 text-[var(--text-secondary)]">Role</dt>
              <dd className="font-medium text-[var(--text-main)]">{user?.role || 'MENTOR'}</dd>
            </div>
          </dl>
        </Card>

        <Card>
          <h2 className="text-sm font-semibold text-[var(--text-main)]">Appearance</h2>
          <p className="mt-1 text-xs text-[var(--text-secondary)]">Choose how CodePulse looks on this device.</p>
          <div className="mt-3 flex flex-wrap gap-2">
            {['light', 'dark', 'system'].map((option) => (
              <Button
                key={option}
                variant={theme === option ? 'primary' : 'secondary'}
                size="sm"
                onClick={() => setTheme(option)}
                className="capitalize"
              >
                {theme === option && <CheckCircle2 className="h-3.5 w-3.5" />}
                {option}
              </Button>
            ))}
          </div>
        </Card>
      </div>
    </MentorLayout>
  );
}
