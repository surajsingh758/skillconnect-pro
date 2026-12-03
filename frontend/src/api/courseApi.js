import { courseClient } from './clients';

export const searchCourses = (params) =>
  courseClient.get('/api/courses', { params }).then((res) => res.data);

export const getCategories = () =>
  courseClient.get('/api/courses/categories').then((res) => res.data);

export const getCourse = (id) =>
  courseClient.get(`/api/courses/${id}`).then((res) => res.data);