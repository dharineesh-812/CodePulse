import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import authApi, { coordinateRefresh } from '../services/authApi';
import { configureCoreAuthCallbacks } from '../services/coreApi';
import { clearAccessToken, setAccessToken as storeAccessToken } from '../utils/authUtils';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [accessToken, setAccessToken] = useState(null);
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);

  const applySession = useCallback((token, profile) => {
    storeAccessToken(token);
    setAccessToken(token);
    setUser(profile);
  }, []);

  const clearSession = useCallback(() => {
    clearAccessToken();
    setAccessToken(null);
    setUser(null);
  }, []);

  useEffect(() => {
    configureCoreAuthCallbacks({
      onRefreshed: applySession,
      onExpired: clearSession,
    });
    return () => {
      configureCoreAuthCallbacks({ onRefreshed: null, onExpired: null });
    };
  }, [applySession, clearSession]);

  // Restore session on page refresh using the HttpOnly refresh cookie
  useEffect(() => {
    let active = true;
    coordinateRefresh()
      .then((data) => {
        if (active) {
          applySession(data.accessToken, data.user);
        }
      })
      .catch(() => {
        if (active) {
          clearSession();
        }
      })
      .finally(() => {
        if (active) {
          setLoading(false);
        }
      });
    return () => {
      active = false;
    };
  }, [applySession, clearSession]);

  const register = useCallback(async ({ name, email, password }) => {
    const res = await authApi.post(
      '/api/auth/register',
      { name, email, password },
      { skipAuthHeader: true }
    );
    return res.data;
  }, []);

  const login = useCallback(
    async ({ email, password }) => {
      const res = await authApi.post(
        '/api/auth/login',
        { email, password },
        { skipAuthHeader: true }
      );
      applySession(res.data.accessToken, res.data.user);
      return res.data;
    },
    [applySession]
  );

  const logout = useCallback(async () => {
    try {
      await authApi.post('/api/auth/logout');
    } catch {
      // Clear local in-memory state regardless of network failure
    } finally {
      clearSession();
    }
  }, [clearSession]);

  const value = useMemo(
    () => ({
      accessToken,
      user,
      loading,
      isAuthenticated: Boolean(accessToken && user),
      register,
      login,
      logout,
      setSession: applySession,
      clearSession,
    }),
    [accessToken, user, loading, register, login, logout, applySession, clearSession]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return ctx;
}
