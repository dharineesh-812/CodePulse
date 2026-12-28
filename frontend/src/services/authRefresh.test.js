import { describe, expect, it, vi } from 'vitest';
import authApi, { coordinateRefresh } from './authApi';

describe('coordinateRefresh', () => {
  it('deduplicates concurrent refresh calls into one request', async () => {
    const spy = vi.spyOn(authApi, 'post').mockImplementation(
      () =>
        new Promise((resolve) => {
          setTimeout(() => resolve({ data: { accessToken: 'new-token', user: { id: '1' } } }), 20);
        })
    );

    const [a, b, c] = await Promise.all([
      coordinateRefresh(),
      coordinateRefresh(),
      coordinateRefresh(),
    ]);

    expect(spy).toHaveBeenCalledTimes(1);
    expect(a.accessToken).toBe('new-token');
    expect(b.accessToken).toBe('new-token');
    expect(c.accessToken).toBe('new-token');
    spy.mockRestore();
  });
});
