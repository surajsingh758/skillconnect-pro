// Turns any axios error into a message a user can read
export function errorMessage(err) {
  if (!err.response) {
    return 'Cannot reach the server. Check that the backend services are running.';
  }
  const data = err.response.data;
  if (data?.errors && Object.keys(data.errors).length > 0) {
    return Object.values(data.errors).join('. ');
  }
  return data?.message || `Request failed (${err.response.status})`;
}