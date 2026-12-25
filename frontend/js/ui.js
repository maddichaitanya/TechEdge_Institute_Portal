// Builds an element. Text is always inserted as text, never as HTML, so API data cannot inject scripts.
function el(tag, attrs = {}, ...children) {
  const node = document.createElement(tag);
  for (const [key, value] of Object.entries(attrs)) {
    if (value === null || value === undefined || value === false) continue;
    if (key === 'class') node.className = value;
    else if (key.startsWith('on') && typeof value === 'function') node.addEventListener(key.slice(2), value);
    else node.setAttribute(key, value === true ? '' : value);
  }
  for (const child of children.flat()) {
    if (child === null || child === undefined || child === false) continue;
    node.append(child instanceof Node ? child : document.createTextNode(String(child)));
  }
  return node;
}

// Loading, empty and error states for any list
function setState(container, kind, message, onRetry) {
  container.replaceChildren();
  const box = el('div', { class: `state state-${kind}`, role: kind === 'error' ? 'alert' : 'status' }, message);
  if (kind === 'error' && onRetry) {
    box.append(' ', el('button', { class: 'btn btn-small', type: 'button', onclick: onRetry }, 'Retry'));
  }
  container.append(box);
}

function formatMoney(value) {
  return new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(value);
}

function titleCase(text) {
  return text.charAt(0) + text.slice(1).toLowerCase();
}

// ---- form error helpers ----
function clearFormErrors(form) {
  form.querySelectorAll('[data-error-for]').forEach(span => { span.textContent = ''; });
  const box = form.querySelector('.alert');
  if (box) { box.hidden = true; box.textContent = ''; }
}

function setFieldError(form, field, message) {
  const span = form.querySelector(`[data-error-for="${CSS.escape(field)}"]`);
  if (span) span.textContent = message;
}

function showFormError(form, message) {
  const box = form.querySelector('.alert');
  if (box) { box.textContent = message; box.hidden = false; }
}

// Shows the server's field-level errors next to the inputs; falls back to one general message
function showFieldErrors(form, err) {
  let shown = 0;
  (err.errors || []).forEach(e => {
    const span = form.querySelector(`[data-error-for="${CSS.escape(e.field)}"]`);
    if (span) { span.textContent = e.detail; shown++; }
  });
  if (!shown) showFormError(form, err.message);
}

// "2026-10-05" -> "5 Oct 2026". Parsed by hand so the timezone cannot shift the day.
function formatDate(iso) {
  if (!iso) return '';
  const [y, m, d] = iso.split('-').map(Number);
  return new Date(y, m - 1, d).toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' });
}

function formatLpa(value) {
  if (value === null || value === undefined) return '-';
  return `${Number(value).toFixed(2)} LPA`;
}

// Only http(s) addresses are used for images. Anything else is ignored.
function isHttpUrl(value) {
  return typeof value === 'string' && /^https?:\/\//i.test(value);
}

// "2026-12-20T10:15:30.123456" -> "20 Dec 2026, 10:15 am". The first 19 characters are always enough.
function formatDateTime(iso) {
  if (!iso) return '';
  const d = new Date(String(iso).slice(0, 19));
  if (isNaN(d)) return String(iso);
  return d.toLocaleString('en-IN', { day: 'numeric', month: 'short', year: 'numeric',
                                     hour: 'numeric', minute: '2-digit' });
}