import { render, screen, waitFor } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import authApi from './services/authApi';
import App from './App.jsx';

describe('App foundation', () => {
  it('renders redesigned CodePulse landing page after failed session restore', async () => {
    vi.spyOn(authApi, 'post').mockRejectedValueOnce(new Error('No session'));
    render(<App />);
    await waitFor(() => {
      expect(screen.getByText(/Build better coding habits/i)).toBeInTheDocument();
    });
    expect(screen.getByText('Separate Daily Emails')).toBeInTheDocument();
    expect(screen.getByText('Mentor Collaboration')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Sign In' })).toBeInTheDocument();
  });
});
