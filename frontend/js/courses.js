const PAGE_SIZE = 6;
let requestCounter = 0;

const form = document.getElementById('filterForm');
const list = document.getElementById('courses');
const pager = document.getElementById('pager');
const resultCount = document.getElementById('resultCount');
const filterError = document.getElementById('filterError');

function buildQuery(page) {
  const data = new FormData(form);
  const params = new URLSearchParams();
  for (const key of ['search', 'category', 'level', 'minFee', 'maxFee']) {
    const value = (data.get(key) || '').toString().trim();
    if (value) params.set(key, value);          // empty filters are not sent
  }
  params.set('sort', data.get('sort') || 'title,asc');
  params.set('page', page);
  params.set('size', PAGE_SIZE);
  return params.toString();
}

async function loadCourses(page = 0) {
  const minFee = form.elements.minFee.value;
  const maxFee = form.elements.maxFee.value;
  if (minFee && maxFee && Number(minFee) > Number(maxFee)) {
    filterError.textContent = 'Minimum fee cannot be greater than maximum fee';
    return;
  }
  filterError.textContent = '';

  const mine = ++requestCounter;               // lets us ignore a slow, outdated response
  setState(list, 'loading', 'Loading courses...');
  pager.replaceChildren();
  resultCount.textContent = '';

  try {
    const data = await apiFetch('/courses?' + buildQuery(page));
    if (mine !== requestCounter) return;
    renderCourses(data);
  } catch (err) {
    if (mine !== requestCounter) return;
    setState(list, 'error', err.message, () => loadCourses(page));
  }
}

function renderCourses(data) {
  if (data.content.length === 0) {
    setState(list, 'empty', 'No courses match your filters');
    return;
  }
  resultCount.textContent = `${data.totalElements} course(s) found`;
  list.replaceChildren(...data.content.map(courseCard));
  renderPager(data);
}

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

function renderPager(data) {
  pager.replaceChildren(
    el('button', { class: 'btn btn-small', type: 'button', disabled: data.page === 0,
                   onclick: () => loadCourses(data.page - 1) }, 'Previous'),
    el('span', { class: 'muted' }, `Page ${data.page + 1} of ${Math.max(data.totalPages, 1)}`),
    el('button', { class: 'btn btn-small', type: 'button', disabled: data.last,
                   onclick: () => loadCourses(data.page + 1) }, 'Next'));
}

form.addEventListener('submit', (event) => { event.preventDefault(); loadCourses(0); });
document.getElementById('resetBtn').addEventListener('click', () => { form.reset(); loadCourses(0); });

loadCourses(0);