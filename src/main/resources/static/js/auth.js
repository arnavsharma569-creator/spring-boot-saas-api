const API_BASE = '';

function getToken() { return localStorage.getItem('accessToken'); }
function isLoggedIn() { return Boolean(getToken()); }
function logout() {
  localStorage.removeItem('accessToken');
  localStorage.removeItem('slotwiseUser');
  window.location.href = 'index.html';
}

async function signupUser(username, password) {
  return fetch(`${API_BASE}/auth/v1/signup`, {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username, password })
  });
}

async function loginUser(username, password) {
  const response = await fetch(`${API_BASE}/auth/v1/login`, {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username, password })
  });
  if (response.ok) {
    const data = await response.json();
    localStorage.setItem('accessToken', data.accessToken);
  }
  return response;
}

async function fetchProtected(path, options = {}) {
  const token = getToken();
  if (!token) throw new Error('Please log in first.');
  const headers = new Headers(options.headers || {});
  headers.set('Authorization', `Bearer ${token}`);
  if (options.body && !headers.has('Content-Type')) headers.set('Content-Type', 'application/json');
  const response = await fetch(`${API_BASE}${path}`, { ...options, headers });
  if (response.status === 401) {
    logout();
    throw new Error('Your session has expired. Please log in again.');
  }
  return response;
}

async function getCurrentUser() {
  const response = await fetchProtected('/api/me');
  if (!response.ok) throw new Error(await readApiError(response));
  const user = await response.json();
  localStorage.setItem('slotwiseUser', JSON.stringify(user));
  return user;
}

async function readApiError(response) {
  try {
    const body = await response.json();
    return body.error || `Request failed (${response.status})`;
  } catch (_) {
    return `Request failed (${response.status})`;
  }
}
