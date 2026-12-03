import { authClient, courseClient, enrollmentClient } from './clients';

const data = (res) => res.data;

// ---- courses (course-service)
export const createCourse = (body) => courseClient.post('/api/courses', body).then(data);
export const updateCourse = (id, body) => courseClient.put(`/api/courses/${id}`, body).then(data);
export const changeCourseStatus = (id, status) =>
  courseClient.patch(`/api/courses/${id}/status`, { status }).then(data);
export const deleteCourse = (id) => courseClient.delete(`/api/courses/${id}`);

// ---- users (auth-service)
export const listUsers = (params) => authClient.get('/api/admin/users', { params }).then(data);
export const changeUserRole = (id, role) =>
  authClient.patch(`/api/admin/users/${id}/role`, { role }).then(data);
export const setUserEnabled = (id, enabled) =>
  authClient.patch(`/api/admin/users/${id}/status`, { enabled }).then(data);

// ---- enrollments (enrollment-service)
export const listEnrollments = (params) => enrollmentClient.get('/api/enrollments', { params }).then(data);
export const getEnrollmentStats = () => enrollmentClient.get('/api/enrollments/stats').then(data);