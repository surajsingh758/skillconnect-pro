import { enrollmentClient } from './clients';

export const enroll = (courseId) =>
  enrollmentClient.post('/api/enrollments', { courseId }).then((res) => res.data);

export const getMyEnrollments = () =>
  enrollmentClient.get('/api/enrollments/my').then((res) => res.data);

export const payForEnrollment = (enrollmentId, method, simulateFailure) =>
  enrollmentClient
    .post(`/api/payments/${enrollmentId}/pay`, { method, simulateFailure })
    .then((res) => res.data);

export const cancelEnrollment = (enrollmentId) =>
  enrollmentClient.post(`/api/enrollments/${enrollmentId}/cancel`).then((res) => res.data);