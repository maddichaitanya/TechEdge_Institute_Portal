function saveSession(data) {
  localStorage.setItem('accessToken', data.accessToken);
  localStorage.setItem('refreshToken', data.refreshToken);
  localStorage.setItem('user', JSON.stringify(data.user));
}

function getUser() {
  try { return JSON.parse(localStorage.getItem('user')); } catch (e) { return null; }
}

function isLoggedIn() {
  return !!localStorage.getItem('accessToken');
}

function logout() {
  localStorage.clear();
  window.location.href = 'login.html';
}

// Convenience only: the server check is what actually protects the data.
function requireLogin(role) {
  if (!isLoggedIn()) { window.location.href = 'login.html'; return false; }
  const user = getUser();
  if (role && (!user || user.role !== role)) { window.location.href = PUBLIC_HOME; return false; }
  return true;
}

// Add a link here when you build a new public page
const NAV_LINKS = [
  { href: 'index.html', label: 'Home' },
  { href: 'courses.html', label: 'Courses' },
  { href: 'offers.html', label: 'Offers' },
  { href: 'placements.html', label: 'Placements' }
];

function renderNav() {
  const nav = document.getElementById('nav');

  if (!nav) return;
  nav.replaceChildren();

  const links = [...NAV_LINKS];
  const user = getUser();
  if (isLoggedIn() && user && user.role === 'STUDENT') {
    links.push({ href: 'dashboard.html', label: 'Dashboard' },
      { href: 'my-enrollments.html', label: 'My enrollments' });
  }
   if (isLoggedIn() && user && user.role === 'ADMIN') {
    links.push({ href: 'admin.html', label: 'Admin' });
  }
  const here = window.location.pathname.split('/').pop() || 'index.html';
  links.forEach(l => nav.append(el('a', { href: l.href, 'aria-current': l.href === here ? 'page' : null }, l.label)));

  if (isLoggedIn()) {
    nav.append(el('span', { class: 'nav-user' }, user ? user.fullName : 'Account'));
    nav.append(el('button', { class: 'link-button', type: 'button', onclick: logout }, 'Logout'));
  } else {
    nav.append(el('a', { href: 'login.html' }, 'Login'), el('a', { href: 'register.html' }, 'Register'));
  }
}

document.addEventListener('DOMContentLoaded', renderNav);