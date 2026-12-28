import { useCallback, useEffect, useState } from 'react';
import { AlertCircle, CheckCircle2, Search, RefreshCw } from 'lucide-react';
import AppHeader from '../../components/AppHeader';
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
  const [data, setData] = useState({ items: [], totalElements: 0, page: 0, totalPages: 0 });
  const [searchInput, setSearchInput] = useState('');
  const [searchQuery, setSearchQuery] = useState('');
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState(null);
  const [selectedStudent, setSelectedStudent] = useState(null);
  const [confirmEndId, setConfirmEndId] = useState(null);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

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

  async function handleEndMentorship(studentId) {
    setError('');
    setSuccess('');
    setBusyId(studentId);
    try {
      await endMentorshipAsMentor(studentId);
      setConfirmEndId(null);
      if (selectedStudent?.studentProfileId === studentId) {
        setSelectedStudent(null);
      }
      setSuccess('Mentorship ended. Your access to this student has been revoked.');
      await loadStudents();
    } catch (err) {
      setError(extractApiError(err, 'Could not end mentorship.'));
    } finally {
      setBusyId(null);
    }
  }

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      <AppHeader />
      <main className="mx-auto max-w-5xl px-6 py-10">
        <div className="rounded-lg border border-slate-200 bg-white p-6">
          <div className="flex flex-wrap items-center justify-between gap-4">
            <div>
              <h1 className="text-xl font-semibold text-slate-900">My Students</h1>
              <p className="mt-1 text-xs text-slate-600">
                Active assigned students:{' '}
                <span className="font-semibold text-slate-900">{data.totalElements}</span>
                . Performance reports will be added in Phases 7–9.
              </p>
            </div>
            <button
              type="button"
              onClick={loadStudents}
              disabled={loading}
              className="inline-flex items-center gap-1 rounded border border-slate-300 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-60"
            >
              <RefreshCw className="h-3.5 w-3.5" />
              Refresh
            </button>
          </div>

          <form onSubmit={handleSearchSubmit} className="mt-5 flex flex-wrap gap-2">
            <div className="relative flex-1 min-w-[220px]">
              <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
              <input
                type="text"
                value={searchInput}
                onChange={(e) => setSearchInput(e.target.value)}
                placeholder="Search by student name or LeetCode username"
                aria-label="Search students"
                className="w-full rounded border border-slate-300 py-2 pl-9 pr-3 text-sm text-slate-900 focus:border-slate-700 focus:outline-none"
              />
            </div>
            <button
              type="submit"
              className="rounded bg-slate-900 px-4 py-2 text-xs font-medium text-white hover:bg-slate-800"
            >
              Search
            </button>
          </form>

          {error && (
            <div role="alert" className="mt-4 flex items-start gap-2 rounded border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-700">
              <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
              <span>{error}</span>
            </div>
          )}

          {success && (
            <div className="mt-4 flex items-center gap-2 rounded border border-emerald-200 bg-emerald-50 px-3 py-2 text-xs text-emerald-800">
              <CheckCircle2 className="h-4 w-4 shrink-0" />
              <span>{success}</span>
            </div>
          )}

          {selectedStudent && (
            <div className="mt-5 rounded border border-slate-200 bg-slate-50 p-4 text-xs">
              <div className="flex items-start justify-between">
                <div>
                  <p className="text-sm font-semibold text-slate-900">
                    {selectedStudent.studentName || 'Student'}
                  </p>
                  <p className="mt-1 font-mono text-slate-700">
                    LeetCode: {selectedStudent.leetcodeUsername}
                  </p>
                  <p className="mt-1 text-slate-600">
                    Mentorship started: {formatDate(selectedStudent.mentorshipStartedAt)}
                  </p>
                  <p className="mt-1 text-slate-500">
                    Last sync: {selectedStudent.lastSyncedAt ? formatDate(selectedStudent.lastSyncedAt) : 'Not synced yet'}
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => setSelectedStudent(null)}
                  className="rounded border border-slate-300 bg-white px-2.5 py-1 text-xs text-slate-700 hover:bg-slate-50"
                >
                  Close
                </button>
              </div>
            </div>
          )}

          {loading ? (
            <p className="mt-6 text-sm text-slate-500">Loading students...</p>
          ) : data.items.length === 0 ? (
            <div className="mt-6 rounded border border-slate-200 bg-slate-50 p-8 text-center text-sm text-slate-600">
              {searchQuery ? 'No assigned students match your search.' : 'No assigned students yet.'}
            </div>
          ) : (
            <div className="mt-6 overflow-x-auto">
              <table className="w-full border-collapse text-left text-sm">
                <thead>
                  <tr className="border-b border-slate-200 text-xs font-medium uppercase tracking-wide text-slate-500">
                    <th className="py-2.5 pr-4">Student</th>
                    <th className="py-2.5 pr-4">LeetCode Username</th>
                    <th className="py-2.5 pr-4">Mentorship Start</th>
                    <th className="py-2.5 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {data.items.map((student) => (
                    <tr key={student.studentProfileId}>
                      <td className="py-3 pr-4 font-medium text-slate-900">
                        {student.studentName || 'Student'}
                      </td>
                      <td className="py-3 pr-4 font-mono text-xs text-slate-800">
                        {student.leetcodeUsername}
                      </td>
                      <td className="py-3 pr-4 text-xs text-slate-600">
                        {formatDate(student.mentorshipStartedAt)}
                      </td>
                      <td className="py-3 text-right">
                        {confirmEndId === student.studentProfileId ? (
                          <div className="inline-flex items-center gap-2">
                            <button
                              type="button"
                              disabled={busyId === student.studentProfileId}
                              onClick={() => handleEndMentorship(student.studentProfileId)}
                              className="rounded bg-red-600 px-2.5 py-1 text-xs font-medium text-white hover:bg-red-700 disabled:opacity-60"
                            >
                              Confirm End
                            </button>
                            <button
                              type="button"
                              onClick={() => setConfirmEndId(null)}
                              className="rounded border border-slate-300 px-2.5 py-1 text-xs text-slate-700"
                            >
                              Cancel
                            </button>
                          </div>
                        ) : (
                          <div className="inline-flex gap-2">
                            <button
                              type="button"
                              onClick={() => handleViewProfile(student.studentProfileId)}
                              className="rounded border border-slate-300 px-3 py-1.5 text-xs font-medium text-slate-800 hover:bg-slate-50"
                            >
                              View Profile
                            </button>
                            <button
                              type="button"
                              onClick={() => setConfirmEndId(student.studentProfileId)}
                              className="rounded border border-red-300 px-3 py-1.5 text-xs font-medium text-red-700 hover:bg-red-50"
                            >
                              End Mentorship
                            </button>
                          </div>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}

          {data.totalPages > 1 && (
            <div className="mt-4 flex items-center justify-end gap-2 text-xs">
              <button
                type="button"
                disabled={page === 0}
                onClick={() => setPage((p) => Math.max(0, p - 1))}
                className="rounded border border-slate-300 px-2.5 py-1 disabled:opacity-50"
              >
                Previous
              </button>
              <span className="text-slate-600">
                Page {data.page + 1} of {data.totalPages}
              </span>
              <button
                type="button"
                disabled={page + 1 >= data.totalPages}
                onClick={() => setPage((p) => p + 1)}
                className="rounded border border-slate-300 px-2.5 py-1 disabled:opacity-50"
              >
                Next
              </button>
            </div>
          )}
        </div>
      </main>
    </div>
  );
}
