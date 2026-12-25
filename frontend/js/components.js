function courseCard(c) {
  const hasDiscount = c.discountedFee !== null && c.discountedFee !== undefined;
  return el('article', { class: 'card' },
    el('div', { class: 'badges' },
      el('span', { class: 'badge' }, titleCase(c.category)),
      el('span', { class: 'badge badge-alt' }, titleCase(c.level))),
    el('h2', { class: 'card-title' }, c.title),
    el('p', { class: 'muted' }, `${c.code} - ${c.durationWeeks} weeks`),
    el('p', {},
      hasDiscount
        ? [el('span', { class: 'price-old' }, formatMoney(c.fee)), ' ', el('strong', {}, formatMoney(c.discountedFee))]
        : el('strong', {}, formatMoney(c.fee))),
    hasDiscount ? el('p', { class: 'offer' }, c.activeOfferTitle) : null,
    el('p', { class: 'muted' },
      c.upcomingBatchCount > 0 ? `${c.upcomingBatchCount} upcoming batch(es)` : 'No upcoming batches'),
    el('a', { class: 'btn btn-small', href: 'course-detail.html?id=' + encodeURIComponent(c.id) }, 'View details'));
}

// Previous / page number / Next. onPage receives the new page number.
function buildPager(data, onPage) {
  return [
    el('button', { class: 'btn btn-small', type: 'button', disabled: data.page === 0,
                   onclick: () => onPage(data.page - 1) }, 'Previous'),
    el('span', { class: 'muted' }, `Page ${data.page + 1} of ${Math.max(data.totalPages, 1)}`),
    el('button', { class: 'btn btn-small', type: 'button', disabled: data.last,
                   onclick: () => onPage(data.page + 1) }, 'Next')
  ];
}

function statItem(value, label) {
  return el('div', { class: 'stat' },
    el('strong', { class: 'stat-value' }, value),
    el('span', { class: 'stat-label' }, label));
}

// One aggregate call. The frontend never downloads all rows to count them.
async function loadPlacementStats(container) {
  setState(container, 'loading', 'Loading placement numbers...');
  try {
    const s = await apiFetch('/placements/stats');
    container.replaceChildren(
      statItem(s.totalPlaced, 'Students placed'),
      statItem(s.hiringPartners, 'Hiring partners'),
      statItem(formatLpa(s.highestPackageLpa), 'Highest package'),
      statItem(formatLpa(s.averagePackageLpa), 'Average package'),
      statItem(s.placementsThisYear, 'Placed this year'));
  } catch (err) {
    setState(container, 'error', err.message, () => loadPlacementStats(container));
  }
}

const STATUS_BADGE = {
  APPLIED: 'badge-warn', APPROVED: 'badge-alt', ACTIVE: 'badge-alt',
  COMPLETED: 'badge-alt', REJECTED: 'badge-bad', DROPPED: 'badge-bad'
};

function statusBadge(status) {
  return el('span', { class: 'badge ' + (STATUS_BADGE[status] || '') }, titleCase(status));
}

// Shows only legal paths of the state machine. Colour is never the only signal:
// the current step is also bold and marked with aria-current.
function timelineFor(status) {
  let steps = ['APPLIED', 'APPROVED', 'ACTIVE', 'COMPLETED'];
  if (status === 'REJECTED') steps = ['APPLIED', 'REJECTED'];
  if (status === 'DROPPED') steps = ['APPLIED', 'APPROVED', 'ACTIVE', 'DROPPED'];
  const current = steps.indexOf(status);
  const bad = status === 'REJECTED' || status === 'DROPPED';

  return el('ol', { class: 'timeline', 'aria-label': 'Application progress' },
    steps.map((step, i) => el('li', {
      class: i < current ? 'done' : (i === current ? (bad ? 'current bad' : 'current') : ''),
      'aria-current': i === current ? 'step' : null
    }, titleCase(step))));
}