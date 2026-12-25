const form = document.getElementById('loginForm');
const submitBtn = document.getElementById('submitBtn');
const pageParams = new URLSearchParams(window.location.search);

// Show a green message after a successful registration
if (pageParams.get('registered')) {
  const notice = document.getElementById('notice');
  notice.textContent = 'Registration successful. Please log in.';
  notice.hidden = false;
}

// Only allow a plain page name like "course-detail.html?id=1". Anything else (for example a full
// web address) is ignored, so nobody can use the login page to bounce users to another website.
function safeNext() {
  const next = pageParams.get('next');
  return next && /^[a-z0-9-]+\.html(\?[a-zA-Z0-9=&%._-]*)?$/.test(next) ? next : null;
}

form.addEventListener('submit', async (event) => {
  event.preventDefault();
  clearFormErrors(form);

  const email = form.elements.email.value.trim();
  const password = form.elements.password.value;

  // client-side checks mirror the server, but only the server's checks count
  let valid = true;
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
    setFieldError(form, 'email', 'Enter a valid email address');
    valid = false;
  }
  if (!password) {
    setFieldError(form, 'password', 'Password is required');
    valid = false;
  }
  if (!valid) return;

  submitBtn.disabled = true;
  submitBtn.textContent = 'Logging in...';
  try {
    const data = await apiFetch('/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password })
    });
    saveSession(data);
    window.location.href = safeNext() || LOGIN_REDIRECT[data.user.role] || PUBLIC_HOME;
  } catch (err) {
    showFieldErrors(form, err);      // wrong password shows here, with no page reload
  } finally {
    submitBtn.disabled = false;
    submitBtn.textContent = 'Login';
  }
});