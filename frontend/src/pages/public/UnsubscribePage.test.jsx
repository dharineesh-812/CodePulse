import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { ThemeProvider } from '../../context/ThemeContext';
import coreApi from '../../services/coreApi';
import UnsubscribePage from './UnsubscribePage';

describe('UnsubscribePage', () => {
  it('inspects token then confirms platform-specific unsubscribe on button click', async () => {
    vi.spyOn(coreApi, 'get').mockResolvedValueOnce({
      data: { platform: 'LEETCODE', alreadyUnsubscribed: false, valid: true },
    });
    vi.spyOn(coreApi, 'post').mockResolvedValueOnce({
      data: { platform: 'LEETCODE', alreadyUnsubscribed: true, valid: true },
    });

    render(
      <ThemeProvider>
        <MemoryRouter initialEntries={['/unsubscribe?token=test-tok']}>
          <Routes>
            <Route path="/unsubscribe" element={<UnsubscribePage />} />
          </Routes>
        </MemoryRouter>
      </ThemeProvider>
    );

    expect(await screen.findByText('Confirm unsubscribe')).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: /Unsubscribe from LEETCODE/i }));

    await waitFor(() => {
      expect(coreApi.post).toHaveBeenCalledWith('/api/subscriptions/unsubscribe', { token: 'test-tok' });
    });
    expect(await screen.findByText('Unsubscribed')).toBeInTheDocument();
  });
});
