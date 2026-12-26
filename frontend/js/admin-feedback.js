registerTab({ id: 'feedback', label: 'Feedback', init: initFeedbackTab });

function initFeedbackTab(panel) {
  const PAGE_SIZE = 6;
  let view = 'pending';                           // 'pending' or 'published'
  let page = 0;
  let counter = 0;

  const notice = createNotice();
  const viewSelect = el('select', { id: 'fb-view', onchange: () => { view = viewSelect.value; load(0); } },
    el('option', { value: 'pending' }, 'Awaiting approval'),
    el('option', { value: 'published' }, 'Published'));
  const count = el('p', { class: 'muted' });
  const results = el('div', { class: 'grid', 'aria-live': 'polite' });
  const pager = el('div', { class: 'pager' });

  panel.append(
    el('h2', {}, 'Student feedback'),
    el('div', { class: 'toolbar' },
      el('div', {}, el('label', { for: 'fb-view' }, 'Show'), viewSelect),
      el('div', {}, el('button', { class: 'btn btn-secondary', type: 'button', onclick: () => load(page) }, 'Refresh'))),
    notice.node, count, results, pager);

  // The same table with two audiences: /feedback/pending is admin only, /feedback is public
  async function load(p) {
    page = p;
    const mine = ++counter;
    setState(results, 'loading', 'Loading feedback...');
    pager.replaceChildren();
    count.textContent = '';
    const path = view === 'pending' ? '/feedback/pending' : '/feedback';
    try {
      const data = await apiFetch(`${path}?page=${p}&size=${PAGE_SIZE}`);
      if (mine !== counter) return;
      if (data.content.length === 0 && p > 0 && data.totalPages > 0) { load(data.totalPages - 1); return; }
      render(data);
    } catch (err) {
      if (mine !== counter) return;
      setState(results, 'error', err.message, () => load(p));
    }
  }

  function render(data) {
    if (data.content.length === 0) {
      setState(results, 'empty', view === 'pending' ? 'Nothing is waiting for approval' : 'No published feedback yet');
      return;
    }
    count.textContent = `${data.totalElements} review(s)`;
    results.replaceChildren(...data.content.map(card));
    pager.replaceChildren(...buildPager(data, load));
  }

  function card(f) {
    const actions = [];
    if (view === 'pending') {
      actions.push(el('button', { class: 'btn btn-small', type: 'button',
        'aria-label': `Approve review by ${f.studentName}`, onclick: (ev) => approve(f, ev.currentTarget) }, 'Approve'));
    }
    actions.push(el('button', { class: 'btn btn-small btn-danger', type: 'button',
      'aria-label': `Delete review by ${f.studentName}`, onclick: (ev) => remove(f, ev.currentTarget) }, 'Delete'));

    return el('article', { class: 'card' },
      el('div', { class: 'enrollment-head' },
        el('h3', { class: 'card-title' }, f.studentName),
        el('span', { class: 'stars', role: 'img', 'aria-label': `${f.rating} out of 5 stars` }, stars(f.rating))),
      el('p', { class: 'muted' }, `${f.courseTitle} - ${formatDateTime(f.createdAt)}`),
      f.comments ? el('p', { class: 'review-text' }, f.comments) : el('p', { class: 'muted' }, 'No comment written.'),
      f.placedAt ? el('span', { class: 'badge badge-alt' }, `Placed at ${f.placedAt}`) : null,
      el('div', { class: 'row-actions' }, actions));
  }

  async function approve(f, button) {
    notice.hide();
    button.disabled = true;
    try {
      await apiFetch(`/feedback/${f.id}/approve`, { method: 'PATCH' });
      notice.show('success', `Review by ${f.studentName} is now public.`);
    } catch (err) {
      notice.show('error', err.message);         // for example 409: already approved by someone else
    }
    load(page);
  }

  async function remove(f, button) {
    if (!window.confirm(`Delete the review by ${f.studentName}? This cannot be undone.`)) return;
    notice.hide();
    button.disabled = true;
    try {
      await apiFetch(`/feedback/${f.id}`, { method: 'DELETE' });
      notice.show('success', 'Review deleted.');
    } catch (err) {
      notice.show('error', err.message);
    }
    load(page);
  }

  load(0);
}