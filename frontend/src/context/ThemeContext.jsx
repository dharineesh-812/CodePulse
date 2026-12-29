import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';

const ThemeContext = createContext(null);
const STORAGE_KEY = 'codepulse-theme';

function resolveTheme(preference) {
  if (preference === 'dark') return 'dark';
  if (preference === 'light') return 'light';
  if (typeof window !== 'undefined' && window.matchMedia) {
    return window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
  }
  return 'light';
}

export function ThemeProvider({ children }) {
  const [preference, setPreferenceState] = useState(() => {
    try {
      return localStorage.getItem(STORAGE_KEY) || 'system';
    } catch {
      return 'system';
    }
  });
  const [resolved, setResolved] = useState(() => resolveTheme(preference));

  const apply = useCallback((pref) => {
    const next = resolveTheme(pref);
    setResolved(next);
    if (typeof document !== 'undefined') {
      document.documentElement.classList.toggle('dark', next === 'dark');
    }
  }, []);

  useEffect(() => {
    apply(preference);
    if (preference !== 'system' || typeof window === 'undefined' || !window.matchMedia) {
      return undefined;
    }
    const mq = window.matchMedia('(prefers-color-scheme: dark)');
    const handler = () => apply('system');
    mq.addEventListener?.('change', handler);
    return () => mq.removeEventListener?.('change', handler);
  }, [preference, apply]);

  const setTheme = useCallback((nextPref) => {
    setPreferenceState(nextPref);
    try {
      localStorage.setItem(STORAGE_KEY, nextPref);
    } catch {
      // Ignore storage failures
    }
  }, []);

  const cycleTheme = useCallback(() => {
    setTheme(preference === 'light' ? 'dark' : preference === 'dark' ? 'system' : 'light');
  }, [preference, setTheme]);

  const value = useMemo(
    () => ({ theme: preference, resolvedTheme: resolved, setTheme, cycleTheme }),
    [preference, resolved, setTheme, cycleTheme]
  );

  return <ThemeContext.Provider value={value}>{children}</ThemeContext.Provider>;
}

export function useTheme() {
  const ctx = useContext(ThemeContext);
  if (!ctx) throw new Error('useTheme must be used within a ThemeProvider');
  return ctx;
}
