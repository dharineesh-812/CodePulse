import { render, screen, waitFor } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import authApi from './services/authApi';
import App from './App.jsx';

describe('App foundation', () => {
  it('renders CodePulse title and core sections after failed session restore', async () => {
    vi.spyOn(authApi, 'post').mockRejectedValueOnce(new Error('No session'));
    render(<App />);
    await waitFor(() => {
      expect(screen.getByText('CodePulse')).toBeInTheDocument();
    });
    expect(screen.getByText('Daily Challenge Emails')).toBeInTheDocument();
    expect(screen.getByText('Dashboard Analytics')).toBeInTheDocument();
    expect(screen.getByText('Mentor Oversight')).toBeInTheDocument();
    expect(screen.getByText('Sign in')).toBeInTheDocument();
  });
});
