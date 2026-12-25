class ApiError extends Error {
  constructor(message, errors, status) {
    super(message);
    this.name = 'ApiError';
    this.errors = errors || [];
    this.status = status;
  }
}

// A wrong password is also a 401, so these calls must not trigger the logout redirect
const AUTH_PATHS = ['/auth/login', '/auth/register', '/auth/refresh'];

async function apiFetch(path, options = {}) {
  const token = localStorage.getItem('accessToken');
  const headers = { ...options.headers };
  if (options.body !== undefined) headers['Content-Type'] = 'application/json';
  if (token) headers['Authorization'] = `Bearer ${token}`;

  let res;
  try {
    res = await fetch(`${API_BASE}${path}`, { ...options, headers });
  } catch (networkError) {
    throw new ApiError('Cannot reach the server. Check that the backend is running.', [], 0);
  }

  if (res.status === 204) return null;                 // DELETE has no body
  const body = await res.json().catch(() => null);

  if (res.status === 401 && !AUTH_PATHS.some(p => path.startsWith(p))) {
    localStorage.clear();
    window.location.href = 'login.html';
    return;
  }
  if (!res.ok) {
    throw new ApiError(body?.message || `Request failed (${res.status})`, body?.errors, res.status);
  }
  return body ? body.data : null;
}
