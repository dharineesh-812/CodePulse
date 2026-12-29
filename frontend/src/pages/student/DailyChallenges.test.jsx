import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { ThemeProvider } from '../../context/ThemeContext';
import coreApi from '../../services/coreApi';
import * as questionApi from '../../services/questionApi';
import DailyChallenges from './DailyChallenges';

vi.mock('../../context/AuthContext', () => ({
  useAuth: () => ({
    user: { id: 'stu-1', email: 'student@example.com', role: 'STUDENT' },
    logout: vi.fn(),
  }),
}));

vi.mock('../../services/questionApi', () => ({
  getDailyQuestions: vi.fn(),
}));

describe('DailyChallenges page', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.spyOn(coreApi, 'get').mockResolvedValue({
      data: { leetcodeEmailEnabled: true, gfgEmailEnabled: false },
    });
  });

  it('renders both LeetCode and GFG cards with official links', async () => {
    questionApi.getDailyQuestions.mockResolvedValueOnce({
      leetcode: {
        title: 'Two Sum',
        difficulty: 'EASY',
        questionDate: '2026-12-28',
        sourceTimezone: 'UTC',
        contentAvailability: 'METADATA_ONLY',
        problemUrl: 'https://leetcode.com/problems/two-sum/',
        stale: false,
      },
      geeksforgeeks: {
        title: "Kadane's Algorithm",
        difficulty: 'MEDIUM',
        questionDate: '2026-12-28',
        sourceTimezone: 'Asia/Kolkata',
        contentAvailability: 'SUMMARY_AND_LINK',
        expectedTimeComplexity: 'O(N)',
        expectedAuxiliarySpaceComplexity: 'O(1)',
        problemUrl: 'https://www.geeksforgeeks.org/problems/kadanes-algorithm/1',
        stale: false,
      },
    });

    render(
      <ThemeProvider>
        <MemoryRouter>
          <DailyChallenges />
        </MemoryRouter>
      </ThemeProvider>
    );

    expect(await screen.findByText('Two Sum')).toBeInTheDocument();
    expect(screen.getByText("Kadane's Algorithm")).toBeInTheDocument();
    const links = screen.getAllByRole('link', { name: /Solve Problem/i });
    expect(links).toHaveLength(2);
    expect(links[0]).toHaveAttribute('href', 'https://leetcode.com/problems/two-sum/');
    expect(links[1]).toHaveAttribute('href', 'https://www.geeksforgeeks.org/problems/kadanes-algorithm/1');
  });

  it('handles partial platform failure and supports retry', async () => {
    questionApi.getDailyQuestions
      .mockResolvedValueOnce({
        leetcode: { contentAvailability: 'UNAVAILABLE', errorMessage: 'LeetCode is temporarily unavailable' },
        geeksforgeeks: {
          title: "Kadane's Algorithm",
          difficulty: 'MEDIUM',
          questionDate: '2026-12-28',
          contentAvailability: 'METADATA_ONLY',
          problemUrl: 'https://www.geeksforgeeks.org/problems/kadanes-algorithm/1',
          stale: false,
        },
      })
      .mockResolvedValueOnce({
        leetcode: {
          title: 'Two Sum',
          difficulty: 'EASY',
          questionDate: '2026-12-28',
          contentAvailability: 'METADATA_ONLY',
          problemUrl: 'https://leetcode.com/problems/two-sum/',
          stale: false,
        },
        geeksforgeeks: {
          title: "Kadane's Algorithm",
          difficulty: 'MEDIUM',
          questionDate: '2026-12-28',
          contentAvailability: 'METADATA_ONLY',
          problemUrl: 'https://www.geeksforgeeks.org/problems/kadanes-algorithm/1',
          stale: false,
        },
      });

    render(
      <ThemeProvider>
        <MemoryRouter>
          <DailyChallenges />
        </MemoryRouter>
      </ThemeProvider>
    );

    expect(await screen.findByText(/LeetCode is temporarily unavailable/i)).toBeInTheDocument();
    expect(screen.getByText("Kadane's Algorithm")).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Retry' }));
    await waitFor(() => expect(questionApi.getDailyQuestions).toHaveBeenCalledTimes(2));
    expect(await screen.findByText('Two Sum')).toBeInTheDocument();
  });
});
