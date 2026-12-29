import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight, Code2, Settings, Users } from 'lucide-react';
import StudentLayout from '../../layouts/StudentLayout';
import PageHeader from '../../components/common/PageHeader';
import Card from '../../components/ui/Card';
import Badge from '../../components/ui/Badge';
import Skeleton from '../../components/ui/Skeleton';
import coreApi from '../../services/coreApi';
import { getStudentMentor } from '../../services/mentorshipApi';

export default function StudentOverview() {
  const [profile, setProfile] = useState(null);
  const [mentor, setMentor] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;
    Promise.allSettled([coreApi.get('/api/student/profile'), getStudentMentor()])
      .then(([pRes, mRes]) => {
        if (!active) return;
        if (pRes.status === 'fulfilled') setProfile(pRes.value.data);
        if (mRes.status === 'fulfilled') setMentor(mRes.value);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  return (
    <StudentLayout title="Overview">
      <PageHeader
        title="Overview"
        description="Your current onboarding, daily email subscriptions, and mentorship status. Performance analytics arrive in Phases 7–8."
      />

      {loading ? (
        <div className="grid gap-4 md:grid-cols-3">
          <Skeleton className="h-32" />
          <Skeleton className="h-32" />
          <Skeleton className="h-32" />
        </div>
      ) : (
        <div className="grid gap-4 md:grid-cols-3">
          <Card>
            <div className="flex items-center justify-between">
              <span className="text-xs font-medium text-[var(--text-secondary)]">LeetCode Handle</span>
              <Code2 className="h-4 w-4 text-[#6366F1] dark:text-[#818CF8]" />
            </div>
            <p className="mt-2 font-mono text-base font-semibold text-[var(--text-main)]">
              {profile?.leetcodeUsername || 'Not configured'}
            </p>
            <div className="mt-2">
              <Badge tone={profile?.leetcodeVerificationStatus === 'FOUND' ? 'success' : 'neutral'}>
                {profile?.leetcodeVerificationStatus || 'UNVERIFIED'}
              </Badge>
            </div>
            <Link to="/student/settings" className="mt-4 inline-flex items-center gap-1 text-xs font-medium text-[#6366F1] hover:underline dark:text-[#818CF8]">
              Manage profile <ArrowRight className="h-3 w-3" />
            </Link>
          </Card>

          <Card>
            <div className="flex items-center justify-between">
              <span className="text-xs font-medium text-[var(--text-secondary)]">Email Subscriptions</span>
              <Settings className="h-4 w-4 text-[#6366F1] dark:text-[#818CF8]" />
            </div>
            <div className="mt-3 space-y-1.5 text-xs">
              <div className="flex items-center justify-between">
                <span className="text-[var(--text-secondary)]">LeetCode Daily</span>
                <Badge tone={profile?.leetcodeEmailEnabled ? 'success' : 'neutral'}>
                  {profile?.leetcodeEmailEnabled ? 'Enabled' : 'Disabled'}
                </Badge>
              </div>
              <div className="flex items-center justify-between">
                <span className="text-[var(--text-secondary)]">GeeksforGeeks POTD</span>
                <Badge tone={profile?.gfgEmailEnabled ? 'success' : 'neutral'}>
                  {profile?.gfgEmailEnabled ? 'Enabled' : 'Disabled'}
                </Badge>
              </div>
            </div>
            <Link to="/student/challenges" className="mt-4 inline-flex items-center gap-1 text-xs font-medium text-[#6366F1] hover:underline dark:text-[#818CF8]">
              Open daily challenges <ArrowRight className="h-3 w-3" />
            </Link>
          </Card>

          <Card>
            <div className="flex items-center justify-between">
              <span className="text-xs font-medium text-[var(--text-secondary)]">Mentorship</span>
              <Users className="h-4 w-4 text-[#6366F1] dark:text-[#818CF8]" />
            </div>
            <p className="mt-2 text-base font-semibold text-[var(--text-main)]">
              {mentor?.activeMentor?.mentorName || mentor?.pendingRequest?.mentorName || 'No mentor assigned'}
            </p>
            <div className="mt-2">
              <Badge tone={mentor?.currentStatus === 'ACCEPTED' ? 'success' : mentor?.currentStatus === 'PENDING' ? 'warning' : 'neutral'}>
                {mentor?.currentStatus || 'NONE'}
              </Badge>
            </div>
            <Link to="/student/mentor" className="mt-4 inline-flex items-center gap-1 text-xs font-medium text-[#6366F1] hover:underline dark:text-[#818CF8]">
              Manage mentor <ArrowRight className="h-3 w-3" />
            </Link>
          </Card>
        </div>
      )}

      <Card className="mt-6 bg-[var(--bg-main)]">
        <h2 className="text-sm font-semibold text-[var(--text-main)]">Upcoming Analytics (Phases 7–8)</h2>
        <p className="mt-1 text-xs leading-5 text-[var(--text-secondary)]">
          Weekly and monthly LeetCode performance reports will appear here inside your dashboard once
          scheduled performance synchronization is enabled. No statistics are fabricated or emailed.
        </p>
      </Card>
    </StudentLayout>
  );
}
