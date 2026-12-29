import { useCallback, useEffect, useState } from 'react';
import { RefreshCw, Search, Users, X } from 'lucide-react';
import MentorLayout from '../../layouts/MentorLayout';
import PageHeader from '../../components/common/PageHeader';
import ConfirmDialog from '../../components/common/ConfirmDialog';
import DataTable from '../../components/ui/DataTable';
import Button from '../../components/ui/Button';
import Card from '../../components/ui/Card';
import Skeleton from '../../components/ui/Skeleton';
import EmptyState from '../../components/ui/EmptyState';
import ErrorState from '../../components/ui/ErrorState';
import { useToast } from '../../context/ToastContext';
import {
  endMentorshipAsMentor,
  getAssignedStudentDetails,
  getAssignedStudents,
} from '../../services/mentorshipApi';
import { extractApiError } from '../../utils/authUtils';

function formatDate(value) {
  if (!value) return '—';
  return new Date(value).toLocaleDateString('en-IN', {
    year: 'numeric',
    month: 'short',
    day: 'numeric',
  });
}

export default function MyStudents() {
  const toast = useToast();
  const [data, setData] = useState({ items: [], totalElements: 0, page: 0, totalPages: 0 });
  const [searchInput, setSearchInput] = useState('');
  const [searchQuery, setSearchQuery] = useState('');
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState(null);
  const [selectedStudent, setSelectedStudent] = useState(null);
  const [confirmEndStudent, setConfirmEndStudent] = useState(null);
  const [error, setError] = useState('');

  const loadStudents = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const res = await getAssignedStudents({ search: searchQuery, page, size: 10 });
      setData(res);
    } catch (err) {
      setError(extractApiError(err, 'Unable to load assigned students.'));
    } finally {
      setLoading(false);
    }
  }, [searchQuery, page]);

  useEffect(() => {
    loadStudents();
  }, [loadStudents]);

  function handleSearchSubmit(event) {
    event.preventDefault();
    setPage(0);
    setSearchQuery(searchInput.trim());
  }

  async function handleViewProfile(studentId) {
    setError('');
    try {
      const details = await getAssignedStudentDetails(studentId);
      setSelectedStudent(details);
    } catch (err) {
      setError(extractApiError(err, 'Could not load student profile.'));
      await loadStudents();
    }
  }

  async function handleEndMentorship() {
    if (!confirmEndStudent) return;
    const studentId = confirmEndStudent.studentProfileId;
    setError('');
    setBusyId(studentId);
    try {
      await endMentorshipAsMentor(studentId);
      setConfirmEndStudent(null);
      if (selectedStudent?.studentProfileId === studentId) {
        setSelectedStudent(null);
      }
      toast.success('Mentorship ended. Access revoked.');
      await loadStudents();
    } catch (err) {
      setError(extractApiError(err, 'Could not end mentorship.'));
    } finally {
      setBusyId(null);
    }
  }

  const columns = [
    {
      key: 'name',
      header: 'Student',
      render: (s) => <span className="font-medium text-[var(--text-main)]">{s.studentName || 'Student'}</span>,
    },
    {
      key: 'leetcode',
      header: 'LeetCode username',
      render: (s) => <span className="font-mono text-xs text-[var(--text-main)]">{s.leetcodeUsername}</span>,
    },
    {
      key: 'started',
      header: 'Mentorship start',
      render: (s) => <span className="text-xs text-[var(--text-secondary)]">{formatDate(s.mentorshipStartedAt)}</span>,
    },
    {
      key: 'sync',
      header: 'Last sync',
      render: (s) => (
        <span className="text-xs text-[var(--text-secondary)]">
          {s.lastSyncedAt ? formatDate(s.lastSyncedAt) : 'Not synced yet'}
        </span>
      ),
    },
    {
      key: 'actions',
      header: 'Actions',
      align: 'right',
      render: (s) => (
        <div className="inline-flex gap-2">
          <Button variant="secondary" size="sm" onClick={() => handleViewProfile(s.studentProfileId)}>
            View Profile
          </Button>
          <Button
            variant="danger"
            size="sm"
            onClick={() => setConfirmEndStudent(s)}
          >
            End Mentorship
          </Button>
        </div>
      ),
    },
  ];

  return (
    <MentorLayout title="My Students">
      <PageHeader
        title="My Students"
        description={`Active assigned students: ${data.totalElements}. Performance reports arrive in Phases 7–9.`}
        actions={
          <Button variant="secondary" size="sm" onClick={loadStudents} disabled={loading}>
            <RefreshCw className="h-3.5 w-3.5" />
            Refresh
          </Button>
        }
      />

      <form onSubmit={handleSearchSubmit} className="mb-5 flex flex-wrap gap-2">
        <div className="relative min-w-[220px] flex-1 max-w-md">
          <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-[var(--text-secondary)]" />
          <input
            type="text"
            value={searchInput}
            onChange={(e) => setSearchInput(e.target.value)}
            placeholder="Search by student name or LeetCode username"
            aria-label="Search students"
            className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-surface)] py-2 pl-9 pr-3 text-sm text-[var(--text-main)] focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/30"
          />
        </div>
        <Button type="submit" size="sm">Search</Button>
      </form>

      {error && (
        <div className="mb-4">
          <ErrorState message={error} onRetry={loadStudents} />
        </div>
      )}

      {selectedStudent && (
        <Card className="mb-5 bg-[var(--bg-elevated)]/40">
          <div className="flex items-start justify-between gap-4">
            <div className="space-y-1 text-xs">
              <p className="text-sm font-semibold text-[var(--text-main)]">
                {selectedStudent.studentName || 'Student'}
              </p>
              <p className="font-mono text-[var(--text-main)]">LeetCode: {selectedStudent.leetcodeUsername}</p>
              <p className="text-[var(--text-secondary)]">
                Mentorship started: {formatDate(selectedStudent.mentorshipStartedAt)}
              </p>
              <p className="text-[var(--text-secondary)]">
                Last sync: {selectedStudent.lastSyncedAt ? formatDate(selectedStudent.lastSyncedAt) : 'Not synced yet'}
              </p>
            </div>
            <button
              type="button"
              onClick={() => setSelectedStudent(null)}
              aria-label="Close student details"
              className="rounded-lg p-1 text-[var(--text-secondary)] hover:bg-[var(--bg-elevated)]"
            >
              <X className="h-4 w-4" />
            </button>
          </div>
        </Card>
      )}

      {loading ? (
        <Skeleton className="h-40 w-full" />
      ) : (
        <DataTable
          columns={columns}
          rows={data.items}
          rowKey={(s) => s.studentProfileId}
          empty={
            <EmptyState
              icon={Users}
              title={searchQuery ? 'No assigned students match your search.' : 'No assigned students yet.'}
              description="Accepted mentorship requests will appear in this directory."
            />
          }
        />
      )}

      {data.totalPages > 1 && (
        <div className="mt-4 flex items-center justify-end gap-2 text-xs">
          <Button variant="secondary" size="sm" disabled={page === 0} onClick={() => setPage((p) => Math.max(0, p - 1))}>
            Previous
          </Button>
          <span className="text-[var(--text-secondary)]">
            Page {data.page + 1} of {data.totalPages}
          </span>
          <Button variant="secondary" size="sm" disabled={page + 1 >= data.totalPages} onClick={() => setPage((p) => p + 1)}>
            Next
          </Button>
        </div>
      )}

      <ConfirmDialog
        open={Boolean(confirmEndStudent)}
        title={`End mentorship with ${confirmEndStudent?.studentName || 'student'}?`}
        description="Ending this mentorship immediately revokes your access to this student's profile and future reports."
        confirmLabel="Confirm End"
        loading={busyId !== null}
        onConfirm={handleEndMentorship}
        onCancel={() => setConfirmEndStudent(null)}
      />
    </MentorLayout>
  );
}
