class ApiError extends Error {
  constructor(message, errors, status) {
    super(message);
    this.name = 'ApiError';
    this.errors = errors || [];
    this.status = status;
  }
}

// A wrong password is also a 401, so these calls must not trigger the refresh or the logout
const AUTH_PATHS = ['/auth/login', '/auth/register', '/auth/refresh'];

let refreshPromise = null;

// If several requests hit 401 together, they share ONE refresh call
function refreshAccessToken() {
  if (!refreshPromise) {
    refreshPromise = doRefresh().finally(() => { refreshPromise = null; });
  }
  return refreshPromise;
}

async function doRefresh() {
  const refreshToken = localStorage.getItem('refreshToken');
  if (!refreshToken) return false;
  try {
    const res = await fetch(`${API_BASE}/auth/refresh`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ refreshToken })
    });
    if (!res.ok) return false;
    const body = await res.json();
    localStorage.setItem('accessToken', body.data.accessToken);
    return true;
  } catch (e) {
    return false;
  }
}

async function apiFetch(path, options = {}, retried = false) {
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

  const isAuthCall = AUTH_PATHS.some(p => path.startsWith(p));
  if (res.status === 401 && !isAuthCall) {
    if (!retried && await refreshAccessToken()) {
      return apiFetch(path, options, true);            // try once more with the new token
    }
    localStorage.clear();
    window.location.href = 'login.html';
    return new Promise(() => {});                      // the page is leaving: never run code after this
  }
  if (!res.ok) {
    throw new ApiError(body?.message || `Request failed (${res.status})`, body?.errors, res.status);
  }
  return body ? body.data : null;
}