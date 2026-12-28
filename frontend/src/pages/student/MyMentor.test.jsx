import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import * as mentorshipApi from '../../services/mentorshipApi';
import MyMentor from './MyMentor';

vi.mock('../../context/AuthContext', () => ({
  useAuth: () => ({
    user: { id: 'stu-1', email: 'student@example.com', role: 'STUDENT' },
    logout: vi.fn(),
  }),
}));

vi.mock('../../services/mentorshipApi', () => ({
  getStudentMentor: vi.fn(),
  requestMentor: vi.fn(),
  cancelMentorRequest: vi.fn(),
  removeCurrentMentor: vi.fn(),
}));

describe('MyMentor page', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('validates mentor email and submits a request', async () => {
    mentorshipApi.getStudentMentor
      .mockResolvedValueOnce({ currentStatus: 'NONE', activeMentor: null, pendingRequest: null, latestEndedRequest: null })
      .mockResolvedValueOnce({
        currentStatus: 'PENDING',
        activeMentor: null,
        pendingRequest: {
          id: 'req-1',
          mentorName: 'Dr. Mentor',
          mentorEmail: 'mentor@example.com',
          status: 'PENDING',
          requestedAt: '2026-12-28T10:00:00Z',
        },
        latestEndedRequest: null,
      });
    mentorshipApi.requestMentor.mockResolvedValueOnce({ id: 'req-1', status: 'PENDING' });

    render(
      <MemoryRouter>
        <MyMentor />
      </MemoryRouter>
    );

    await screen.findByText('Choose Your Mentor');
    fireEvent.change(screen.getByLabelText(/Mentor email address/i), { target: { value: 'invalid-email' } });
    fireEvent.click(screen.getByRole('button', { name: /Send Request/i }));
    expect(await screen.findByRole('alert')).toHaveTextContent(/valid registered mentor email/i);

    fireEvent.change(screen.getByLabelText(/Mentor email address/i), { target: { value: 'mentor@example.com' } });
    fireEvent.click(screen.getByRole('button', { name: /Send Request/i }));

    await waitFor(() => {
      expect(mentorshipApi.requestMentor).toHaveBeenCalledWith('mentor@example.com');
    });
    expect(await screen.findByText('Pending approval')).toBeInTheDocument();
  });

  it('cancels a pending request and handles removal confirmation for active mentor', async () => {
    mentorshipApi.getStudentMentor
      .mockResolvedValueOnce({
        currentStatus: 'PENDING',
        pendingRequest: {
          id: 'req-1',
          mentorName: 'Dr. Mentor',
          mentorEmail: 'mentor@example.com',
          requestedAt: '2026-12-28T10:00:00Z',
        },
      })
      .mockResolvedValueOnce({
        currentStatus: 'ACCEPTED',
        activeMentor: {
          id: 'req-1',
          mentorName: 'Dr. Mentor',
          mentorEmail: 'mentor@example.com',
          respondedAt: '2026-12-28T11:00:00Z',
        },
      })
      .mockResolvedValueOnce({ currentStatus: 'REVOKED', activeMentor: null, pendingRequest: null });
    mentorshipApi.cancelMentorRequest.mockResolvedValueOnce({ status: 'CANCELLED' });
    mentorshipApi.removeCurrentMentor.mockResolvedValueOnce({ status: 'REVOKED' });

    render(
      <MemoryRouter>
        <MyMentor />
      </MemoryRouter>
    );

    fireEvent.click(await screen.findByRole('button', { name: /Cancel Request/i }));
    await waitFor(() => expect(mentorshipApi.cancelMentorRequest).toHaveBeenCalledWith('req-1'));

    fireEvent.click(await screen.findByRole('button', { name: /Remove Mentor/i }));
    expect(screen.getByText(/immediately revokes their access/i)).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: /Confirm Remove/i }));
    await waitFor(() => expect(mentorshipApi.removeCurrentMentor).toHaveBeenCalledTimes(1));
  });

  it('displays API error state when loading fails', async () => {
    mentorshipApi.getStudentMentor.mockRejectedValueOnce({
      response: { status: 503, data: { message: 'Service temporarily unavailable' } },
    });

    render(
      <MemoryRouter>
        <MyMentor />
      </MemoryRouter>
    );

    expect(await screen.findByRole('alert')).toHaveTextContent(/Service temporarily unavailable/i);
  });
});
