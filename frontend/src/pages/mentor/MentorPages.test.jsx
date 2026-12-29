import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { ThemeProvider } from '../../context/ThemeContext';
import * as mentorshipApi from '../../services/mentorshipApi';
import RoleProtectedRoute from '../../components/RoleProtectedRoute';
import StudentRequests from './StudentRequests';
import MyStudents from './MyStudents';

const mockUser = { id: 'men-1', email: 'mentor@example.com', role: 'MENTOR' };

vi.mock('../../context/AuthContext', () => ({
  useAuth: () => ({
    user: mockUser,
    isAuthenticated: true,
    loading: false,
    logout: vi.fn(),
  }),
}));

vi.mock('../../services/mentorshipApi', () => ({
  getMentorRequests: vi.fn(),
  acceptMentorRequest: vi.fn(),
  rejectMentorRequest: vi.fn(),
  getAssignedStudents: vi.fn(),
  getAssignedStudentDetails: vi.fn(),
  endMentorshipAsMentor: vi.fn(),
}));

describe('Mentor pages and route protection', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('accepts a pending student request and shows updated empty state', async () => {
    mentorshipApi.getMentorRequests
      .mockResolvedValueOnce({
        items: [
          {
            requestId: 'r-1',
            studentName: 'Alice Student',
            studentEmail: 'alice@example.com',
            leetcodeUsername: 'alice_lc',
            requestedAt: '2026-12-28T09:00:00Z',
          },
        ],
        totalElements: 1,
        page: 0,
        totalPages: 1,
      })
      .mockResolvedValueOnce({ items: [], totalElements: 0, page: 0, totalPages: 0 });
    mentorshipApi.acceptMentorRequest.mockResolvedValueOnce({ status: 'ACCEPTED' });

    render(
      <ThemeProvider>
        <MemoryRouter>
          <StudentRequests />
        </MemoryRouter>
      </ThemeProvider>
    );

    expect(await screen.findByText('Alice Student')).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: 'Accept' }));

    await waitFor(() => expect(mentorshipApi.acceptMentorRequest).toHaveBeenCalledWith('r-1'));
    expect(await screen.findByText('No pending student requests.')).toBeInTheDocument();
  });

  it('lists assigned students and triggers search query', async () => {
    mentorshipApi.getMentorRequests.mockResolvedValue({ items: [], totalElements: 0, page: 0, totalPages: 0 });
    mentorshipApi.getAssignedStudents
      .mockResolvedValueOnce({
        items: [
          {
            studentProfileId: 's-1',
            studentName: 'Bob Student',
            leetcodeUsername: 'bob_lc',
            mentorshipStartedAt: '2026-12-28T09:00:00Z',
          },
        ],
        totalElements: 1,
        page: 0,
        totalPages: 1,
      })
      .mockResolvedValueOnce({ items: [], totalElements: 0, page: 0, totalPages: 0 });

    render(
      <ThemeProvider>
        <MemoryRouter>
          <MyStudents />
        </MemoryRouter>
      </ThemeProvider>
    );

    expect(await screen.findByText('Bob Student')).toBeInTheDocument();
    fireEvent.change(screen.getByLabelText('Search students'), { target: { value: 'missing' } });
    fireEvent.click(screen.getByRole('button', { name: 'Search' }));

    await waitFor(() => {
      expect(mentorshipApi.getAssignedStudents).toHaveBeenLastCalledWith({
        search: 'missing',
        page: 0,
        size: 10,
      });
    });
    expect(await screen.findByText('No assigned students match your search.')).toBeInTheDocument();
  });

  it('blocks mentor role from student-only route', () => {
    render(
      <MemoryRouter>
        <RoleProtectedRoute allowedRoles={['STUDENT']}>
          <div>Student secret</div>
        </RoleProtectedRoute>
      </MemoryRouter>
    );
    expect(screen.getByText('Access Restricted')).toBeInTheDocument();
    expect(screen.queryByText('Student secret')).not.toBeInTheDocument();
  });
});
