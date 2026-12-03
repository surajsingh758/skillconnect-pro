import axios from 'axios';
import { AUTH_URL, COURSE_URL, ENROLLMENT_URL } from '../config';
import {
  forceLogout, getAccessToken, getRefreshToken, isExpiringSoon, refreshAccessToken,
} from './session';

function createClient(baseURL) {
  const client = axios.create({ baseURL });

  // 1. Attach the access token. Refresh it first if it is about to expire.
  client.interceptors.request.use(async (config) => {
    let token = getAccessToken();
    if (token && getRefreshToken() && isExpiringSoon(token)) {
      try {
        token = await refreshAccessToken();
      } catch {
        forceLogout();
        token = null;
      }
    }
    if (token) config.headers.Authorization = `Bearer ${token}`;
    return config;
  });

  // 2. If the server still answers 401, refresh once and retry the request
  client.interceptors.response.use(
    (response) => response,
    async (error) => {
      const original = error.config;
      if (error.response?.status === 401 && original && !original._retried && getRefreshToken()) {
        original._retried = true;
        try {
          const token = await refreshAccessToken();
          original.headers.Authorization = `Bearer ${token}`;
          return client(original);
        } catch {
          forceLogout();
        }
      }
      return Promise.reject(error);
    },
  );

  return client;
}

export const authClient = createClient(AUTH_URL);
export const courseClient = createClient(COURSE_URL);
export const enrollmentClient = createClient(ENROLLMENT_URL);