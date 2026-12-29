registerTab({ id: 'offers', label: 'Offers', init: initOffersTab });

function initOffersTab(panel) {
  const notice = createNotice();
  const results = el('div', { 'aria-live': 'polite' });

  panel.append(
    el('h2', {}, 'Offers'),
    el('div', { class: 'toolbar' },
      el('div', {}, el('button', { class: 'btn', type: 'button', onclick: createOffer }, 'New offer')),
      el('div', {}, el('button', { class: 'btn btn-secondary', type: 'button', onclick: load }, 'Refresh'))),
    notice.node, results);

  async function load() {
    setState(results, 'loading', 'Loading offers...');
    try {
      const offers = await apiFetch('/offers/all');        // includes expired and inactive offers
      if (offers.length === 0) { setState(results, 'empty', 'No offers yet. Create the first one.'); return; }
      const headers = ['Offer', 'Discount', 'Valid', 'State', 'Actions'];
      results.replaceChildren(el('div', { class: 'table-wrap' },
        el('table', { class: 'data-table wide' },
          el('caption', { class: 'muted' }, 'When several live offers apply to a course, the highest discount wins.'),
          el('thead', {}, el('tr', {}, headers.map(h => el('th', { scope: 'col' }, h)))),
          el('tbody', {}, offers.map(row)))));
    } catch (err) {
      setState(results, 'error', err.message, load);
    }
  }

  // "Live" comes from the server. The other labels only explain why an offer is not live.
  function stateOf(o) {
    if (!o.active) return ['Inactive', 'badge-bad'];
    if (o.live) return ['Live', 'badge-alt'];
    if (o.validFrom > todayIso()) return ['Starts later', 'badge-warn'];
    return ['Ended', 'badge-warn'];
  }

  function row(o) {
    const [label, cls] = stateOf(o);
    return el('tr', {},
      el('td', {}, o.title, el('span', { class: 'cell-sub' }, o.couponCode ? 'Code: ' + o.couponCode : 'No coupon code')),
      el('td', { class: 'num' }, `${o.discountPercent}%`),
      el('td', {}, `${formatDate(o.validFrom)} to ${formatDate(o.validTo)}`),
      el('td', {}, el('span', { class: 'badge ' + cls }, label)),
      el('td', {}, el('div', { class: 'row-actions' },
        el('button', { class: 'btn btn-small', type: 'button', 'aria-label': 'Edit ' + o.title, onclick: () => editOffer(o) }, 'Edit'),
        el('button', { class: 'btn btn-small btn-secondary', type: 'button', 'aria-label': 'Courses for ' + o.title,
                       onclick: () => manageCourses(o) }, 'Courses'),
        o.active
          ? el('button', { class: 'btn btn-small btn-danger', type: 'button', 'aria-label': 'Deactivate ' + o.title,
                           onclick: () => deactivate(o) }, 'Deactivate')
          : el('button', { class: 'btn btn-small btn-secondary', type: 'button', 'aria-label': 'Activate ' + o.title,
                           onclick: () => activate(o) }, 'Activate'))));
  }

  function offerFields(o) {
    return [
      { name: 'title', label: 'Title', required: true, maxlength: 150, value: o?.title },
      { name: 'description', label: 'Description (optional)', type: 'textarea', value: o?.description },
      { name: 'discountPercent', label: 'Discount (%)', type: 'number', required: true, min: '0.01', max: '100', step: '0.01',
        value: o?.discountPercent },
      { name: 'couponCode', label: 'Coupon code (optional)', maxlength: 30, value: o?.couponCode,
        hint: 'Unique. It is saved in capital letters.' },
      { name: 'validFrom', label: 'Valid from', type: 'date', required: true, value: o?.validFrom },
      { name: 'validTo', label: 'Valid to', type: 'date', required: true, value: o?.validTo,
        hint: 'The offer can be used until the end of this day.' }
    ];
  }

  function offerBody(v) {
    return { title: v.title, description: v.description || null, discountPercent: Number(v.discountPercent),
             couponCode: v.couponCode || null, validFrom: v.validFrom, validTo: v.validTo };
  }

  async function createOffer() {
    const ok = await openFormDialog({
      title: 'New offer', fields: offerFields(null), submitLabel: 'Create offer',
      onSubmit: (v) => apiFetch('/offers', { method: 'POST', body: JSON.stringify(offerBody(v)) })
    });
    if (ok) { notice.show('success', 'Offer created. Link it to courses with the Courses button.'); load(); }
  }

  async function editOffer(o) {
    const ok = await openFormDialog({
      title: 'Edit offer', intro: o.title, fields: offerFields(o), submitLabel: 'Save changes',
      onSubmit: (v) => apiFetch('/offers/' + o.id, { method: 'PUT', body: JSON.stringify(offerBody(v)) })
    });
    if (ok) { notice.show('success', 'Offer updated.'); load(); }
  }

  async function deactivate(o) {
    if (!window.confirm(`Deactivate "${o.title}"? Students will no longer get this discount.`)) return;
    notice.hide();
    try {
      await apiFetch('/offers/' + o.id, { method: 'DELETE' });
      notice.show('success', `"${o.title}" is now inactive.`);
    } catch (err) {
      notice.show('error', err.message);
    }
    load();
  }

  async function activate(o) {
    notice.hide();
    try {
      await apiFetch(`/offers/${o.id}/activate`, { method: 'PATCH' });
      notice.show('success', `"${o.title}" is active again.`);
    } catch (err) {
      notice.show('error', err.message);
    }
    load();
  }

  // A small dialog: see which courses get this offer, link a new one, unlink one
  function manageCourses(o) {
    const msg = createNotice();
    const listBox = el('div', { 'aria-live': 'polite' });
    const select = el('select', { id: 'link-course', 'aria-label': 'Course to link' });
    const linkBtn = el('button', { class: 'btn btn-small', type: 'button', onclick: addLink }, 'Link course');
    let linked = [];
    let courses = [];

    openInfoDialog('Courses for ' + o.title, el('div', {},
      msg.node,
      el('p', { class: 'muted' }, 'This offer applies to these courses:'),
      listBox,
      el('label', { for: 'link-course' }, 'Add a course'),
      el('div', { class: 'toolbar' }, el('div', {}, select), linkBtn)));

    async function refresh() {
      setState(listBox, 'loading', 'Loading...');
      try {
        [linked, courses] = await Promise.all([apiFetch(`/offers/${o.id}/courses`), loadActiveCourses()]);
        renderLinks();
      } catch (err) {
        setState(listBox, 'error', err.message, refresh);
      }
    }

    function renderLinks() {
      if (linked.length === 0) {
        setState(listBox, 'empty', 'Not linked to any course yet');
      } else {
        listBox.replaceChildren(el('ul', { class: 'link-list' }, linked.map(c => el('li', {},
          el('span', {}, `${c.title} (${c.code}) `, c.active ? null : el('span', { class: 'badge badge-warn' }, 'Inactive')),
          el('button', { class: 'btn btn-small btn-secondary', type: 'button', 'aria-label': 'Unlink ' + c.title,
                         onclick: () => unlink(c) }, 'Unlink')))));
      }
      const linkedIds = new Set(linked.map(c => c.id));
      const free = courses.filter(c => !linkedIds.has(c.id));
      select.replaceChildren(
        el('option', { value: '' }, free.length ? 'Choose a course...' : 'Every active course is linked'),
        ...free.map(c => el('option', { value: c.id }, `${c.title} (${c.code})`)));
      linkBtn.disabled = free.length === 0;
    }

    async function addLink() {
      if (!select.value) { msg.show('error', 'Choose a course first'); return; }
      msg.hide();
      linkBtn.disabled = true;
      try {
        await apiFetch(`/courses/${select.value}/offers/${o.id}`, { method: 'POST' });
        msg.show('success', 'Course linked.');
      } catch (err) {
        msg.show('error', err.message);
      }
      refresh();
    }

    async function unlink(c) {
      msg.hide();
      try {
        await apiFetch(`/courses/${c.id}/offers/${o.id}`, { method: 'DELETE' });
        msg.show('success', 'Course unlinked.');
      } catch (err) {
        msg.show('error', err.message);
      }
      refresh();
    }

    refresh();
  }

  load();
}