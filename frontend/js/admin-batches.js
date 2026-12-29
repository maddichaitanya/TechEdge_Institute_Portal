registerTab({ id: 'batches', label: 'Batches', init: initBatchesTab });

function initBatchesTab(panel) {
  const PAGE_SIZE = 10;
  const MODES = [{ value: 'ONLINE', label: 'Online' }, { value: 'OFFLINE', label: 'Offline' }, { value: 'HYBRID', label: 'Hybrid' }];
  const STATUSES = [{ value: 'UPCOMING', label: 'Upcoming' }, { value: 'ONGOING', label: 'Ongoing' }, { value: 'COMPLETED', label: 'Completed' }];
  const STATUS_CLASS = { UPCOMING: '', ONGOING: 'badge-alt', COMPLETED: 'badge-warn' };
  let page = 0;
  let counter = 0;

  const notice = createNotice();
  const statusSelect = el('select', { id: 'bat-status', onchange: () => load(0) },
    el('option', { value: '' }, 'All statuses'), ...STATUSES.map(s => el('option', { value: s.value }, s.label)));
  const modeSelect = el('select', { id: 'bat-mode', onchange: () => load(0) },
    el('option', { value: '' }, 'All modes'), ...MODES.map(m => el('option', { value: m.value }, m.label)));
  const sortSelect = el('select', { id: 'bat-sort', onchange: () => load(0) },
    el('option', { value: 'startDate,asc' }, 'Start date (earliest first)'),
    el('option', { value: 'startDate,desc' }, 'Start date (latest first)'));
  const count = el('p', { class: 'muted' });
  const results = el('div', { 'aria-live': 'polite' });
  const pager = el('div', { class: 'pager' });

  panel.append(
    el('h2', {}, 'Batches'),
    el('div', { class: 'toolbar' },
      el('div', {}, el('label', { for: 'bat-status' }, 'Status'), statusSelect),
      el('div', {}, el('label', { for: 'bat-mode' }, 'Mode'), modeSelect),
      el('div', {}, el('label', { for: 'bat-sort' }, 'Sort by'), sortSelect),
      el('div', {}, el('button', { class: 'btn', type: 'button', onclick: createBatch }, 'New batch')),
      el('div', {}, el('button', { class: 'btn btn-secondary', type: 'button', onclick: () => load(page) }, 'Refresh'))),
    notice.node, count, results, pager);

  async function load(p) {
    page = p;
    const mine = ++counter;
    setState(results, 'loading', 'Loading batches...');
    pager.replaceChildren();
    count.textContent = '';
    const params = new URLSearchParams({ page: p, size: PAGE_SIZE, sort: sortSelect.value });
    if (statusSelect.value) params.set('status', statusSelect.value);
    if (modeSelect.value) params.set('mode', modeSelect.value);
    try {
      const data = await apiFetch('/batches?' + params);
      if (mine !== counter) return;
      render(data);
    } catch (err) {
      if (mine !== counter) return;
      setState(results, 'error', err.message, () => load(p));
    }
  }

  function render(data) {
    if (data.content.length === 0) { setState(results, 'empty', 'No batches match these filters'); return; }
    count.textContent = `${data.totalElements} batch(es)`;
    const headers = ['Batch', 'Dates', 'Schedule', 'Seats', 'Status', 'Actions'];
    results.replaceChildren(el('div', { class: 'table-wrap' },
      el('table', { class: 'data-table wide' },
        el('caption', { class: 'muted' }, 'Seats are held when an admin approves an application, so you cannot edit them directly.'),
        el('thead', {}, el('tr', {}, headers.map(h => el('th', { scope: 'col' }, h)))),
        el('tbody', {}, data.content.map(row)))));
    pager.replaceChildren(...buildPager(data, load));
  }

  function row(b) {
    return el('tr', {},
      el('td', {}, b.batchCode, el('span', { class: 'cell-sub' }, b.courseTitle)),
      el('td', {}, `${formatDate(b.startDate)} to ${formatDate(b.endDate)}`),
      el('td', {}, titleCase(b.mode),
        el('span', { class: 'cell-sub' }, `${b.timing || 'Timing not set'} - ${b.trainerName || 'No trainer yet'}`)),
      el('td', { class: 'num' }, `${b.availableSeats} free of ${b.totalSeats}`,
        b.availableSeats === 0 ? el('span', { class: 'cell-sub' }, 'Full') : null),
      el('td', {}, el('span', { class: 'badge ' + (STATUS_CLASS[b.status] || '') }, titleCase(b.status))),
      el('td', {}, el('button', { class: 'btn btn-small', type: 'button',
                                  'aria-label': 'Edit batch ' + b.batchCode, onclick: () => editBatch(b) }, 'Edit')));
  }

  function batchFields(b, courseOptions) {
    const isEdit = !!b;
    const taken = isEdit ? b.totalSeats - b.availableSeats : 0;
    const fields = [
      { name: 'courseId', label: 'Course', type: 'select', required: true, disabled: isEdit,
        value: b?.courseId, options: courseOptions },
      { name: 'batchCode', label: 'Batch code', required: true, maxlength: 30, value: b?.batchCode,
        hint: 'Unique, for example JAVA-FS-2027-C' },
      { name: 'startDate', label: 'Start date', type: 'date', required: true, value: b?.startDate,
        min: isEdit ? undefined : todayIso() },
      { name: 'endDate', label: 'End date', type: 'date', required: true, value: b?.endDate },
      { name: 'timing', label: 'Timing (optional)', maxlength: 50, value: b?.timing, hint: 'For example 09:00-11:00' },
      { name: 'mode', label: 'Mode', type: 'select', required: true, value: b?.mode,
        options: [{ value: '', label: 'Choose...' }, ...MODES] },
      { name: 'trainerName', label: 'Trainer (optional)', maxlength: 100, value: b?.trainerName },
      { name: 'totalSeats', label: 'Total seats', type: 'number', required: true, min: '1', step: '1', value: b?.totalSeats,
        hint: isEdit ? `${taken} seat(s) are already taken, so the total cannot go below that.`
                     : 'A new batch starts with all seats free.' }
    ];
    if (isEdit) {
      fields.push({ name: 'status', label: 'Status', type: 'select', required: true, value: b.status, options: STATUSES });
    }
    return fields;
  }

  function batchBody(v, isEdit) {
    const body = { courseId: Number(v.courseId), batchCode: v.batchCode, startDate: v.startDate, endDate: v.endDate,
                   timing: v.timing || null, mode: v.mode, trainerName: v.trainerName || null,
                   totalSeats: Number(v.totalSeats) };
    if (isEdit) body.status = v.status;
    return body;
  }

  async function createBatch() {
    notice.hide();
    let courses;
    try {
      courses = await loadActiveCourses();
    } catch (err) {
      notice.show('error', err.message);
      return;
    }
    if (courses.length === 0) { notice.show('error', 'There are no active courses. Create a course first.'); return; }
    const options = [{ value: '', label: 'Choose a course...' },
                     ...courses.map(c => ({ value: c.id, label: `${c.title} (${c.code})` }))];
    const ok = await openFormDialog({
      title: 'New batch', fields: batchFields(null, options), submitLabel: 'Create batch',
      onSubmit: (v) => apiFetch('/batches', { method: 'POST', body: JSON.stringify(batchBody(v, false)) })
    });
    if (ok) { notice.show('success', 'Batch created.'); sortSelect.value = 'startDate,desc'; load(0); }
  }

  async function editBatch(b) {
    // A batch never moves to another course, so the course is shown but cannot be changed
    const options = [{ value: b.courseId, label: b.courseTitle }];
    const ok = await openFormDialog({
      title: 'Edit batch', intro: b.batchCode, fields: batchFields(b, options), submitLabel: 'Save changes',
      onSubmit: (v) => apiFetch('/batches/' + b.id, { method: 'PUT', body: JSON.stringify(batchBody(v, true)) })
    });
    if (ok) { notice.show('success', 'Batch updated.'); load(page); }
  }

  load(0);
}