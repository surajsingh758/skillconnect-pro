import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import * as authApi from '../api/authApi';
import { SESSION_KEY, clearSession, getRefreshToken, getUser, saveSession } from '../api/session';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => getUser());

  useEffect(() => {
    const onForcedLogout = () => setUser(null);
    // Keeps several open tabs in sync: logging out or in on one tab updates the others
    const onStorage = (event) => {
      if (event.key === SESSION_KEY) setUser(getUser());
    };
    window.addEventListener('skillconnect:logout', onForcedLogout);
    window.addEventListener('storage', onStorage);
    return () => {
      window.removeEventListener('skillconnect:logout', onForcedLogout);
      window.removeEventListener('storage', onStorage);
    };
  }, []);

  const login = useCallback(async (email, password) => {
    saveSession(await authApi.login(email, password));
    setUser(getUser());
  }, []);

  const register = useCallback(async (name, email, password) => {
    saveSession(await authApi.register(name, email, password));
    setUser(getUser());
  }, []);

  const logout = useCallback(async () => {
    const refreshToken = getRefreshToken();
    clearSession();
    setUser(null);
    if (refreshToken) {
      try {
        await authApi.logout(refreshToken);   // revokes the refresh token on the server
      } catch {
        // already logged out locally, nothing else to do
      }
    }
  }, []);

  const value = useMemo(
    () => ({ user, isAuthenticated: !!user, isAdmin: user?.role === 'ADMIN', login, register, logout }),
    [user, login, register, logout],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  return useContext(AuthContext);
}