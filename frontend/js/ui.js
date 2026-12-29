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

function stars(rating) {
  const r = Math.max(0, Math.min(5, Number(rating) || 0));
  return '\u2605'.repeat(r) + '\u2606'.repeat(5 - r);
}

// A message box that a page can show and hide
function createNotice() {
  const node = el('div', { class: 'alert', role: 'status', hidden: true });
  return {
    node,
    show(kind, message) {
      node.className = kind === 'success' ? 'alert alert-success' : 'alert';
      node.textContent = message;
      node.hidden = false;
    },
    hide() { node.hidden = true; }
  };
}

// A modal form on the native <dialog> element: Esc closes it, focus stays inside, the page
// behind is inert. onSubmit(values) must return a promise. If it throws, the server's message
// is shown INSIDE the dialog and the dialog stays open. Resolves true after a success, else false.
function openFormDialog(config) {
  return new Promise((resolve) => {
    let succeeded = false;
    const errorBox = el('div', { class: 'alert', role: 'alert', hidden: true });
    const cancelBtn = el('button', { class: 'btn btn-secondary', type: 'button', onclick: () => dialog.close() }, 'Cancel');
    const submitBtn = el('button', { class: 'btn', type: 'submit' }, config.submitLabel || 'Save');

    const fieldNodes = config.fields.map((f) => {
      const id = 'dlg-' + f.name;
      const common = { id, name: f.name, 'aria-describedby': 'err-' + f.name, disabled: f.disabled };
      let control;
      if (f.type === 'textarea') {
        control = el('textarea', { ...common, rows: '3', maxlength: f.maxlength }, f.value ?? '');
      } else if (f.type === 'select') {
        control = el('select', common, f.options.map(o =>
          el('option', { value: o.value, selected: String(o.value) === String(f.value ?? '') }, o.label)));
      } else {
        control = el('input', { ...common, type: f.type || 'text', value: f.value, min: f.min, max: f.max,
                                step: f.step, maxlength: f.maxlength });
      }
      return [
        el('label', { for: id }, f.label),
        control,
        f.hint ? el('span', { class: 'hint' }, f.hint) : null,
        el('span', { class: 'field-error', id: 'err-' + f.name, 'data-error-for': f.name })
      ];
    });

    const form = el('form', { novalidate: true },
      el('h2', { id: 'dlg-title' }, config.title),
      config.intro ? el('p', { class: 'muted' }, config.intro) : null,
      errorBox,
      ...fieldNodes,
      el('div', { class: 'dialog-actions' }, cancelBtn, submitBtn));
    const dialog = el('dialog', { class: 'dialog', 'aria-labelledby': 'dlg-title' }, form);

    dialog.addEventListener('close', () => { dialog.remove(); resolve(succeeded); });

    form.addEventListener('submit', async (event) => {
      event.preventDefault();
      clearFormErrors(form);
      const values = {};
      let valid = true;
      config.fields.forEach((f) => {
        values[f.name] = form.elements[f.name].value.trim();
        if (f.required && !values[f.name]) { setFieldError(form, f.name, 'This field is required'); valid = false; }
      });
      if (!valid) return;

      submitBtn.disabled = true;
      cancelBtn.disabled = true;
      try {
        await config.onSubmit(values);
        succeeded = true;
        dialog.close();
      } catch (err) {
        showFieldErrors(form, err);      // 409 and 422 messages from the server appear here
        submitBtn.disabled = false;
        cancelBtn.disabled = false;
      }
    });

    document.body.append(dialog);
    dialog.showModal();
  });
}

// A dialog that just shows content with a Close button. Returns the dialog element.
function openInfoDialog(title, content) {
  const dialog = el('dialog', { class: 'dialog dialog-wide', 'aria-labelledby': 'info-title' },
    el('h2', { id: 'info-title' }, title),
    content,
    el('div', { class: 'dialog-actions' },
      el('button', { class: 'btn btn-secondary', type: 'button', onclick: () => dialog.close() }, 'Close')));
  dialog.addEventListener('close', () => dialog.remove());
  document.body.append(dialog);
  dialog.showModal();
  return dialog;
}

// Today as "2026-12-26" using the browser's local date
function todayIso() {
  const d = new Date();
  const p = (n) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`;
}