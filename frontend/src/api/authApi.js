import axios from 'axios';
import { AUTH_URL } from '../config';

const plain = axios.create({ baseURL: AUTH_URL });

export const login = (email, password) =>
  plain.post('/api/auth/login', { email, password }).then((res) => res.data);

export const register = (name, email, password) =>
  plain.post('/api/auth/register', { name, email, password }).then((res) => res.data);

export const logout = (refreshToken) =>
  plain.post('/api/auth/logout', { refreshToken });