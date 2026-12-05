import React, { createContext, useCallback, useContext, useMemo, useState } from 'react';
import {
  apiRequest,
  clearStoredSession,
  loadStoredSession,
  saveStoredSession
} from '../api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [session, setSession] = useState(() => loadStoredSession());

  const handleUnauthorized = useCallback(() => {
    clearStoredSession();
    setSession(null);
  }, []);

  const loginWithGoogle = useCallback(async (idToken) => {
    const data = await apiRequest('/api/auth/google', {
      method: 'POST',
      body: JSON.stringify({ idToken })
    });
    const nextSession = {
      accessToken: data.accessToken,
      user: data.user
    };
    saveStoredSession(nextSession);
    setSession(nextSession);
    return nextSession;
  }, []);

  const logout = useCallback(async () => {
    const token = session?.accessToken;
    try {
      if (token) {
        await apiRequest('/api/auth/logout', { method: 'POST' }, token);
      }
    } catch {
      // Clear local session regardless of server logout failure.
    } finally {
      clearStoredSession();
      setSession(null);
    }
  }, [session]);

  const authFetch = useCallback(
    (path, options = {}) =>
      apiRequest(path, options, session?.accessToken || null, handleUnauthorized),
    [session, handleUnauthorized]
  );

  const value = useMemo(
    () => ({
      session,
      user: session?.user || null,
      token: session?.accessToken || null,
      isAuthenticated: Boolean(session?.accessToken && session?.user),
      loginWithGoogle,
      logout,
      authFetch
    }),
    [session, loginWithGoogle, logout, authFetch]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used inside AuthProvider');
  }
  return ctx;
}
