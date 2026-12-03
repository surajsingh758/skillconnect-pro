import { authClient } from './clients';

export const getMe = () => authClient.get('/api/auth/me').then((res) => res.data);

export const changePassword = (currentPassword, newPassword) =>
  authClient.post('/api/auth/change-password', { currentPassword, newPassword });