/**
 * Production environment. When the SPA is served by nginx in Docker, API calls
 * are made to the same origin under `/api` and proxied to the backend.
 */
export const environment = {
  production: true,
  apiBaseUrl: '/api/v1',
};
