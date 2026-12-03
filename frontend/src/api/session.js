import axios from 'axios';
import { AUTH_URL } from '../config';
import { setFlash } from '../utils/flash';

export const SESSION_KEY = 'skillconnect.session';

export function loadSession() {
  try {
    return JSON.parse(localStorage.getItem(SESSION_KEY));
  } catch {
    return null;
  }
}

// data = the AuthResponse from /login, /register or /refresh
export function saveSession(data) {
  localStorage.setItem(SESSION_KEY, JSON.stringify({
    accessToken: data.token,
    refreshToken: data.refreshToken,
    user: { id: data.userId, name: data.name, email: data.email, role: data.role },
  }));
}

export function clearSession() {
  localStorage.removeItem(SESSION_KEY);
}

export const getAccessToken = () => loadSession()?.accessToken ?? null;
export const getRefreshToken = () => loadSession()?.refreshToken ?? null;
export const getUser = () => loadSession()?.user ?? null;

// Ends the session everywhere in the app (the AuthContext listens for this event)
export function forceLogout() {
  clearSession();
  setFlash('warning', 'Your session expired. Please log in again.');
  window.dispatchEvent(new Event('skillconnect:logout'));
}

function tokenExpiryMs(token) {
  try {
    const payload = JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')));
    return payload.exp * 1000;
  } catch {
    return 0;
  }
}

// True when the token is expired or will expire within the margin
export function isExpiringSoon(token, marginMs = 30_000) {
  return tokenExpiryMs(token) - Date.now() < marginMs;
}

let refreshPromise = null;

function withLock(task) {
  // The browser lock makes two open tabs take turns, so they never refresh at the same moment
  if (navigator.locks) return navigator.locks.request('skillconnect-refresh', task);
  return task();
}

// Exchanges the refresh token for a new pair. Concurrent callers share one request.
export function refreshAccessToken() {
  if (!refreshPromise) {
    const usedRefreshToken = getRefreshToken();
    refreshPromise = withLock(async () => {
      if (getRefreshToken() !== usedRefreshToken) {
        return getAccessToken();            // another tab already refreshed
      }
      const { data } = await axios.post(`${AUTH_URL}/api/auth/refresh`, { refreshToken: usedRefreshToken });
      saveSession(data);
      return data.token;
    }).finally(() => {
      refreshPromise = null;
    });
  }
  return refreshPromise;
}