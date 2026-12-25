const STATUS_HELP = {
  APPLIED: 'Waiting for an admin to review your application. No seat is held yet.',
  APPROVED: 'Approved. Your seat is held for you.',
  ACTIVE: 'Your batch is running.',
  COMPLETED: 'You completed this course. Well done!',
  REJECTED: 'This application was not accepted.',
  DROPPED: 'You left this batch.'
};

const listBox = document.getElementById('list');
const noticeBox = document.getElementById('notice');
const filterSelect = document.getElementById('statusFilter');
const countBox = document.getElementById('count');
let enrollments = [];

if (requireLogin('STUDENT')) {
  filterSelect.addEventListener('change', render);      // own data only and a short list, so filter here
  load();
}

function showNotice(kind, message) {
  noticeBox.className = kind === 'success' ? 'alert alert-success' : 'alert';
  noticeBox.textContent = message;
  noticeBox.hidden = false;
  noticeBox.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
}

async function load() {
  setState(listBox, 'loading', 'Loading your enrollments...');
  try {
    enrollments = (await apiFetch('/enrollments/my')) || [];
    render();
  } catch (err) {
    setState(listBox, 'error', err.message, load);
  }
}

function render() {
  const wanted = filterSelect.value;
  const shown = wanted ? enrollments.filter(e => e.status === wanted) : enrollments;
  countBox.textContent = enrollments.length ? `${shown.length} of ${enrollments.length} shown` : '';

  if (enrollments.length === 0) {
    setState(listBox, 'empty', 'You have not applied to any batch yet.');
    listBox.firstChild.append(' ', el('a', { href: 'courses.html' }, 'Browse courses'));
    return;
  }
  if (shown.length === 0) {
    setState(listBox, 'empty', 'No enrollments with this status');
    return;
  }
  listBox.replaceChildren(...shown.map(enrollmentCard));
}

function fact(label, value) {
  return [el('dt', {}, label), el('dd', {}, value)];
}

function enrollmentCard(e) {
  const rows = [...fact('Course fee', formatMoney(e.originalFee))];
  if (e.appliedOffer) rows.push(...fact('Offer applied', e.appliedOffer));
  rows.push(...fact('Payable fee', formatMoney(e.payableFee)));

  if (['APPROVED', 'ACTIVE', 'COMPLETED'].includes(e.status)) {
    const paid = Number(e.feePaid) || 0;
    rows.push(...fact('Paid so far', formatMoney(paid)));
    rows.push(...fact('Balance', formatMoney(Math.max(0, Number(e.payableFee) - paid))));
    if (e.paymentRef) rows.push(...fact('Last payment reference', e.paymentRef));
  }

  return el('article', { class: 'card' },
    el('div', { class: 'enrollment-head' },
      el('h2', { class: 'card-title' }, e.courseTitle), statusBadge(e.status)),
    el('p', { class: 'muted' }, `Batch ${e.batchCode} - applied ${formatDateTime(e.appliedAt)}`),
    timelineFor(e.status),
    el('p', {}, STATUS_HELP[e.status] || ''),
    e.decidedAt ? el('p', { class: 'muted' }, `Decision on ${formatDateTime(e.decidedAt)}`) : null,
    e.remarks ? el('p', {}, el('strong', {}, 'Note from the institute: '), e.remarks) : null,
    el('dl', { class: 'facts' }, ...rows),
    e.status === 'APPLIED'
      ? el('button', { class: 'btn btn-small btn-secondary', type: 'button',
                       onclick: (ev) => withdraw(e, ev.currentTarget) }, 'Withdraw application')
      : null);
}

async function withdraw(e, button) {
  if (!window.confirm(`Withdraw your application for ${e.courseTitle} (${e.batchCode})?`)) return;
  noticeBox.hidden = true;
  button.disabled = true;
  try {
    await apiFetch('/enrollments/' + e.id, { method: 'DELETE' });
    showNotice('success', 'Your application was withdrawn.');
  } catch (err) {
    // for example 409: an admin approved it in the meantime. Show why, then refresh the real status.
    showNotice('error', err.message);
  }
  await load();
}