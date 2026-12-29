import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight, Inbox, Users } from 'lucide-react';
import MentorLayout from '../../layouts/MentorLayout';
import PageHeader from '../../components/common/PageHeader';
import Card from '../../components/ui/Card';
import Skeleton from '../../components/ui/Skeleton';
import { getAssignedStudents, getMentorRequests } from '../../services/mentorshipApi';

export default function MentorOverview() {
  const [counts, setCounts] = useState({ pending: 0, students: 0 });
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;
    Promise.all([getMentorRequests(0, 1), getAssignedStudents({ page: 0, size: 1 })])
      .then(([reqRes, stuRes]) => {
        if (!active) return;
        setCounts({
          pending: reqRes?.totalElements || 0,
          students: stuRes?.totalElements || 0,
        });
      })
      .catch(() => {})
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  return (
    <MentorLayout title="Overview" pendingCountOverride={counts.pending}>
      <PageHeader
        title="Mentor Overview"
        description="Live summary of your pending requests and actively assigned students."
      />

      {loading ? (
        <div className="grid gap-4 sm:grid-cols-2">
          <Skeleton className="h-28" />
          <Skeleton className="h-28" />
        </div>
      ) : (
        <div className="grid gap-4 sm:grid-cols-2">
          <Card>
            <div className="flex items-center justify-between">
              <span className="text-xs font-medium text-[var(--text-secondary)]">Assigned Students</span>
              <Users className="h-4 w-4 text-[#6366F1] dark:text-[#818CF8]" />
            </div>
            <p className="mt-2 text-3xl font-semibold text-[var(--text-main)]">{counts.students}</p>
            <Link to="/mentor/students" className="mt-3 inline-flex items-center gap-1 text-xs font-medium text-[#6366F1] hover:underline dark:text-[#818CF8]">
              View student directory <ArrowRight className="h-3 w-3" />
            </Link>
          </Card>

          <Card>
            <div className="flex items-center justify-between">
              <span className="text-xs font-medium text-[var(--text-secondary)]">Pending Requests</span>
              <Inbox className="h-4 w-4 text-[#6366F1] dark:text-[#818CF8]" />
            </div>
            <p className="mt-2 text-3xl font-semibold text-[var(--text-main)]">{counts.pending}</p>
            <Link to="/mentor/requests" className="mt-3 inline-flex items-center gap-1 text-xs font-medium text-[#6366F1] hover:underline dark:text-[#818CF8]">
              Review requests <ArrowRight className="h-3 w-3" />
            </Link>
          </Card>
        </div>
      )}

      <Card className="mt-6 bg-[var(--bg-main)]">
        <h2 className="text-sm font-semibold text-[var(--text-main)]">Student Performance Reports (Phase 9)</h2>
        <p className="mt-1 text-xs leading-5 text-[var(--text-secondary)]">
          Weekly and monthly student performance dashboards will be added once scheduled LeetCode synchronization
          is complete in Phase 7.
        </p>
      </Card>
    </MentorLayout>
  );
}
