registerTab({ id: 'courses', label: 'Courses', init: initCoursesTab });

function initCoursesTab(panel) {
  const PAGE_SIZE = 10;
  const CATEGORY_OPTIONS = [
    { value: '', label: 'Choose...' }, { value: 'TECHNICAL', label: 'Technical' },
    { value: 'APTITUDE', label: 'Aptitude' }, { value: 'COMMUNICATION', label: 'Communication' }];
  const LEVEL_OPTIONS = [
    { value: '', label: 'Choose...' }, { value: 'BEGINNER', label: 'Beginner' },
    { value: 'INTERMEDIATE', label: 'Intermediate' }, { value: 'ADVANCED', label: 'Advanced' }];
  let page = 0;
  let counter = 0;

  const notice = createNotice();
  const sortSelect = el('select', { id: 'crs-sort', onchange: () => load(0) },
    el('option', { value: 'id,desc' }, 'Newest first'),
    el('option', { value: 'title,asc' }, 'Title (A to Z)'),
    el('option', { value: 'fee,desc' }, 'Fee (high to low)'));
  const count = el('p', { class: 'muted' });
  const results = el('div', { 'aria-live': 'polite' });
  const pager = el('div', { class: 'pager' });

  panel.append(
    el('h2', {}, 'Courses'),
    el('div', { class: 'toolbar' },
      el('div', {}, el('label', { for: 'crs-sort' }, 'Sort by'), sortSelect),
      el('div', {}, el('button', { class: 'btn', type: 'button', onclick: createCourse }, 'New course')),
      el('div', {}, el('button', { class: 'btn btn-secondary', type: 'button', onclick: () => load(page) }, 'Refresh'))),
    notice.node, count, results, pager);

  // This list includes inactive courses. The public list does not.
  async function load(p) {
    page = p;
    const mine = ++counter;
    setState(results, 'loading', 'Loading courses...');
    pager.replaceChildren();
    count.textContent = '';
    try {
      const data = await apiFetch(`/courses/all?page=${p}&size=${PAGE_SIZE}&sort=${sortSelect.value}`);
      if (mine !== counter) return;
      render(data);
    } catch (err) {
      if (mine !== counter) return;
      setState(results, 'error', err.message, () => load(p));
    }
  }

  function render(data) {
    if (data.content.length === 0) { setState(results, 'empty', 'No courses yet. Create the first one.'); return; }
    count.textContent = `${data.totalElements} course(s)`;
    const headers = ['Code', 'Course', 'Weeks', 'Fee', 'Status', 'Actions'];
    results.replaceChildren(el('div', { class: 'table-wrap' },
      el('table', { class: 'data-table' },
        el('caption', { class: 'muted' }, 'All courses, including inactive ones.'),
        el('thead', {}, el('tr', {}, headers.map(h => el('th', { scope: 'col' }, h)))),
        el('tbody', {}, data.content.map(row)))));
    pager.replaceChildren(...buildPager(data, load));
  }

  function row(c) {
    return el('tr', {},
      el('td', {}, c.code),
      el('td', {}, c.title, el('span', { class: 'cell-sub' }, `${titleCase(c.category)} - ${titleCase(c.level)}`)),
      el('td', { class: 'num' }, c.durationWeeks),
      el('td', { class: 'num' }, formatMoney(c.fee)),
      el('td', {}, el('span', { class: 'badge ' + (c.active ? 'badge-alt' : 'badge-warn') }, c.active ? 'Active' : 'Inactive')),
      el('td', {}, el('div', { class: 'row-actions' },
        el('button', { class: 'btn btn-small', type: 'button', 'aria-label': 'Edit ' + c.title, onclick: () => editCourse(c) }, 'Edit'),
        c.active
          ? el('button', { class: 'btn btn-small btn-danger', type: 'button', 'aria-label': 'Deactivate ' + c.title,
                           onclick: () => deactivate(c) }, 'Deactivate')
          : el('button', { class: 'btn btn-small btn-secondary', type: 'button', 'aria-label': 'Activate ' + c.title,
                           onclick: () => activate(c) }, 'Activate'))));
  }

  // Field names match the API, so the server's field errors land next to the right input
  function courseFields(c) {
    return [
      { name: 'code', label: 'Course code', required: true, maxlength: 20, value: c?.code,
        hint: 'Unique, for example JAVA-FS. It is saved in capital letters.' },
      { name: 'title', label: 'Title', required: true, maxlength: 150, value: c?.title },
      { name: 'description', label: 'Description (optional)', type: 'textarea', value: c?.description },
      { name: 'category', label: 'Category', type: 'select', required: true, value: c?.category, options: CATEGORY_OPTIONS },
      { name: 'level', label: 'Level', type: 'select', required: true, value: c?.level, options: LEVEL_OPTIONS },
      { name: 'durationWeeks', label: 'Duration (weeks)', type: 'number', required: true, min: '1', step: '1', value: c?.durationWeeks },
      { name: 'fee', label: 'Fee (INR)', type: 'number', required: true, min: '0.01', step: '0.01', value: c?.fee }
    ];
  }

  function courseBody(v) {
    return { code: v.code, title: v.title, description: v.description || null, category: v.category,
             level: v.level, durationWeeks: Number(v.durationWeeks), fee: Number(v.fee) };
  }

  async function createCourse() {
    const ok = await openFormDialog({
      title: 'New course', fields: courseFields(null), submitLabel: 'Create course',
      onSubmit: (v) => apiFetch('/courses', { method: 'POST', body: JSON.stringify(courseBody(v)) })
    });
    if (ok) { notice.show('success', 'Course created.'); sortSelect.value = 'id,desc'; load(0); }
  }

  async function editCourse(c) {
    const ok = await openFormDialog({
      title: 'Edit course', intro: c.title, fields: courseFields(c), submitLabel: 'Save changes',
      onSubmit: (v) => apiFetch('/courses/' + c.id, { method: 'PUT', body: JSON.stringify(courseBody(v)) })
    });
    if (ok) { notice.show('success', 'Course updated.'); load(page); }
  }

  // Soft delete: the row stays in the database so enrollments and exams keep their history.
  async function deactivate(c) {
    if (!window.confirm(`Deactivate "${c.title}"? It disappears from the public site. Existing records are kept.`)) return;
    notice.hide();
    try {
      await apiFetch('/courses/' + c.id, { method: 'DELETE' });
      notice.show('success', `"${c.title}" is now inactive.`);
    } catch (err) {
      notice.show('error', err.message);        // 409: the course still has open enrollments
    }
    load(page);
  }

  async function activate(c) {
    notice.hide();
    try {
      await apiFetch(`/courses/${c.id}/activate`, { method: 'PATCH' });
      notice.show('success', `"${c.title}" is active again.`);
    } catch (err) {
      notice.show('error', err.message);
    }
    load(page);
  }

  load(0);
}