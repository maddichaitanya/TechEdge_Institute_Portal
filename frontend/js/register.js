const form = document.getElementById('registerForm');
const submitBtn = document.getElementById('submitBtn');

const MIN_YEAR = 1980;
const MAX_YEAR = new Date().getFullYear() + 5;      // the brief: current year plus 5
form.elements.graduationYear.min = MIN_YEAR;
form.elements.graduationYear.max = MAX_YEAR;

const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const PASSWORD_RE = /^(?=.*[A-Za-z])(?=.*\d)(?=.*[^A-Za-z0-9]).{8,}$/;

// Mirrors the server rules for quick feedback. Only the server's checks count.
function validate(v) {
  const errors = {};
  if (v.fullName.length < 3 || v.fullName.length > 100) errors.fullName = 'Name must be 3 to 100 characters';
  if (!EMAIL_RE.test(v.email)) errors.email = 'Enter a valid email address';
  if (!/^\d{10}$/.test(v.phone)) errors.phone = 'Phone must be exactly 10 digits';
  if (!PASSWORD_RE.test(v.password)) {
    errors.password = 'Use at least 8 characters with a letter, a digit and a special character';
  }
  if (v.confirmPassword !== v.password) errors.confirmPassword = 'Passwords do not match';
  if (v.graduationYear !== '') {
    const year = Number(v.graduationYear);
    if (!Number.isInteger(year) || year < MIN_YEAR || year > MAX_YEAR) {
      errors.graduationYear = `Year must be between ${MIN_YEAR} and ${MAX_YEAR}`;
    }
  }
  return errors;
}

// clear a field's message as soon as the user edits it
form.addEventListener('input', (event) => {
  const span = form.querySelector(`[data-error-for="${CSS.escape(event.target.name)}"]`);
  if (span) span.textContent = '';
});

form.addEventListener('submit', async (event) => {
  event.preventDefault();
  clearFormErrors(form);

  const v = {
    fullName: form.elements.fullName.value.trim(),
    email: form.elements.email.value.trim(),
    phone: form.elements.phone.value.trim(),
    password: form.elements.password.value,
    confirmPassword: form.elements.confirmPassword.value,
    qualification: form.elements.qualification.value.trim(),
    graduationYear: form.elements.graduationYear.value.trim(),
    city: form.elements.city.value.trim()
  };

  const errors = validate(v);
  const fields = Object.keys(errors);
  if (fields.length) {
    fields.forEach(f => setFieldError(form, f, errors[f]));
    form.elements[fields[0]].focus();
    return;
  }

  // Send only what the server needs. There is deliberately NO "role" field.
  const body = { fullName: v.fullName, email: v.email, phone: v.phone, password: v.password };
  if (v.qualification) body.qualification = v.qualification;
  if (v.graduationYear) body.graduationYear = Number(v.graduationYear);
  if (v.city) body.city = v.city;

  submitBtn.disabled = true;
  submitBtn.textContent = 'Creating account...';
  try {
    await apiFetch('/auth/register', { method: 'POST', body: JSON.stringify(body) });
    window.location.href = 'login.html?registered=1';
  } catch (err) {
    if (err.status === 409) setFieldError(form, 'email', err.message);   // email already registered
    else showFieldErrors(form, err);                                      // field errors from the API
  } finally {
    submitBtn.disabled = false;
    submitBtn.textContent = 'Register';
  }
});