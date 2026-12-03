// Removes empty values so they are not sent as ?keyword=&status=
export function cleanParams(params) {
  return Object.fromEntries(Object.entries(params).filter(([, v]) => v !== '' && v != null));
}