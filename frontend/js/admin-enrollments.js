registerTab({ id: 'enrollments', label: 'Enrollments', init: initEnrollmentsTab });

function initEnrollmentsTab(panel) {
  const PAGE_SIZE = 10;
  const STATUSES = ['APPLIED', 'APPROVED', 'ACTIVE', 'COMPLETED', 'REJECTED', 'DROPPED'];
  let page = 0;
  let counter = 0;

  const notice = createNotice();
  const statusSelect = el('select', { id: 'enr-status', onchange: () => load(0) },
    el('option', { value: '' }, 'All statuses'),
    ...STATUSES.map(s => el('option', { value: s }, titleCase(s))));
  const batchSelect = el('select', { id: 'enr-batch', onchange: () => load(0) },
    el('option', { value: '' }, 'All batches'));
  const count = el('p', { class: 'muted' });
  const results = el('div', { 'aria-live': 'polite' });
  const pager = el('div', { class: 'pager' });

  panel.append(
    el('h2', {}, 'Enrollments'),
    el('div', { class: 'toolbar' },
      el('div', {}, el('label', { for: 'enr-status' }, 'Status'), statusSelect),
      el('div', {}, el('label', { for: 'enr-batch' }, 'Batch'), batchSelect),
      el('div', {}, el('button', { class: 'btn btn-secondary', type: 'button', onclick: () => load(page) }, 'Refresh'))),
    notice.node, count, results, pager);

  // fill the batch filter. If this fails, the filter just stays on "All batches"
  apiFetch('/batches?size=100&sort=batchCode,asc')
    .then(d => d.content.forEach(b => batchSelect.append(el('option', { value: b.id }, b.batchCode))))
    .catch(err => console.warn('Batches not loaded', err));

  async function load(p) {
    page = p;
    const mine = ++counter;                       // ignore a slow, outdated response
    setState(results, 'loading', 'Loading enrollments...');
    pager.replaceChildren();
    count.textContent = '';
    const params = new URLSearchParams({ page: p, size: PAGE_SIZE });
    if (statusSelect.value) params.set('status', statusSelect.value);
    if (batchSelect.value) params.set('batchId', batchSelect.value);
    try {
      const data = await apiFetch('/enrollments?' + params);
      if (mine !== counter) return;
      if (data.content.length === 0 && p > 0 && data.totalPages > 0) {   // the last row of a page was removed
        load(data.totalPages - 1);
        return;
      }
      render(data);
    } catch (err) {
      if (mine !== counter) return;
      setState(results, 'error', err.message, () => load(p));
    }
  }

  function render(data) {
    if (data.content.length === 0) {
      setState(results, 'empty', 'No enrollments match these filters');
      return;
    }
    count.textContent = `${data.totalElements} enrollment(s)`;
    const headers = ['#', 'Student', 'Course and batch', 'Status', 'Applied', 'Payable fee', 'Paid', 'Actions'];
    results.replaceChildren(el('div', { class: 'table-wrap' },
      el('table', { class: 'data-table wide' },
        el('caption', { class: 'muted' }, 'Enrollment applications. The newest are first.'),
        el('thead', {}, el('tr', {}, headers.map(h => el('th', { scope: 'col' }, h)))),
        el('tbody', {}, data.content.map(row)))));
    pager.replaceChildren(...buildPager(data, load));
  }

  function row(e) {
    return el('tr', {},
      el('td', {}, e.id),
      el('td', {}, e.studentName),
      el('td', {}, e.courseTitle, el('span', { class: 'cell-sub' }, e.batchCode)),
      el('td', {}, statusBadge(e.status)),
      el('td', {}, formatDateTime(e.appliedAt)),
      el('td', { class: 'num' }, formatMoney(e.payableFee),
        e.appliedOffer ? el('span', { class: 'cell-sub' }, e.appliedOffer) : null),
      el('td', { class: 'num' }, formatMoney(e.feePaid || 0)),
      el('td', {}, actionCell(e)));
  }

  const balanceOf = (e) => Math.max(0, Number(e.payableFee) - Number(e.feePaid || 0));

  function actionButton(e, label, className, handler) {
    return el('button', { class: 'btn btn-small ' + className, type: 'button',
                          'aria-label': `${label}: ${e.studentName}, ${e.batchCode}`, onclick: handler }, label);
  }

  // These buttons only follow the state machine to save clicks. The SERVER enforces every rule.
  function actionCell(e) {
    const buttons = [];
    if (e.status === 'APPLIED') {
      buttons.push(actionButton(e, 'Approve', '', () => decide(e, 'approve')));
      buttons.push(actionButton(e, 'Reject', 'btn-danger', () => decide(e, 'reject')));
    }
    if (e.status === 'APPROVED') {
      buttons.push(actionButton(e, 'Mark active', '', () => changeStatus(e, 'ACTIVE', 'Mark as active')));
    }
    if (e.status === 'ACTIVE') {
      buttons.push(actionButton(e, 'Mark completed', '', () => changeStatus(e, 'COMPLETED', 'Mark as completed')));
      buttons.push(actionButton(e, 'Mark dropped', 'btn-danger', () => changeStatus(e, 'DROPPED', 'Mark as dropped')));
    }
    if (['APPROVED', 'ACTIVE', 'COMPLETED'].includes(e.status) && balanceOf(e) > 0) {
      buttons.push(actionButton(e, 'Record payment', 'btn-secondary', () => recordPayment(e)));
    }
    return buttons.length
      ? el('div', { class: 'row-actions' }, buttons)
      : el('span', { class: 'muted' }, 'No actions');
  }

  const who = (e) => `${e.studentName} - ${e.courseTitle} (${e.batchCode}).`;

  async function decide(e, kind) {
    const approve = kind === 'approve';
    const ok = await openFormDialog({
      title: approve ? 'Approve application' : 'Reject application',
      intro: who(e) + (approve ? ' One seat will be held for this student.' : ''),
      fields: [{ name: 'remarks', type: 'textarea', maxlength: 255, required: !approve,
                 label: approve ? 'Note to the student (optional)' : 'Reason (required, the student can see it)' }],
      submitLabel: approve ? 'Approve' : 'Reject',
      onSubmit: (v) => apiFetch(`/enrollments/${e.id}/${kind}`,
        { method: 'POST', body: JSON.stringify(v.remarks ? { remarks: v.remarks } : {}) })
    });
    if (ok) notice.show('success', `Enrollment #${e.id} ${approve ? 'approved' : 'rejected'}.`);
    load(page);                                   // also refreshes if the dialog was closed after an error
  }

  async function changeStatus(e, status, title) {
    const ok = await openFormDialog({
      title, intro: who(e),
      fields: [{ name: 'remarks', label: 'Note (optional)', type: 'textarea', maxlength: 255 }],
      submitLabel: 'Confirm',
      onSubmit: (v) => apiFetch(`/enrollments/${e.id}/status`,
        { method: 'PATCH', body: JSON.stringify(v.remarks ? { status, remarks: v.remarks } : { status }) })
    });
    if (ok) notice.show('success', `Enrollment #${e.id} is now ${titleCase(status)}.`);
    load(page);
  }

  async function recordPayment(e) {
    const balance = balanceOf(e);
    const ok = await openFormDialog({
      title: 'Record payment', intro: who(e),
      fields: [
        { name: 'amount', label: 'Amount (INR)', type: 'number', required: true,
          value: balance, min: '0.01', step: '0.01', hint: `Balance due: ${formatMoney(balance)}` },
        { name: 'paymentRef', label: 'Payment reference', required: true, maxlength: 60,
          hint: 'No payment gateway is used. The reference is stored exactly as typed.' }],
      submitLabel: 'Record payment',
      onSubmit: (v) => apiFetch(`/enrollments/${e.id}/payment`,
        { method: 'POST', body: JSON.stringify({ amount: Number(v.amount), paymentRef: v.paymentRef }) })
    });
    if (ok) notice.show('success', `Payment recorded for enrollment #${e.id}.`);
    load(page);
  }

  load(0);
}