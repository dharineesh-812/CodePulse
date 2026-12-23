import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import App from './App.jsx';

describe('App foundation', () => {
  it('renders CodePulse title and core sections', () => {
    render(<App />);
    expect(screen.getByText('CodePulse')).toBeInTheDocument();
    expect(screen.getByText('Daily Challenge Emails')).toBeInTheDocument();
    expect(screen.getByText('Dashboard Analytics')).toBeInTheDocument();
    expect(screen.getByText('Mentor Oversight')).toBeInTheDocument();
  });
});
