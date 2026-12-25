const PAGE_SIZE = 10;
let requestCounter = 0;

const form = document.getElementById('filterForm');
const results = document.getElementById('results');
const pager = document.getElementById('pager');
const resultCount = document.getElementById('resultCount');

// Fill the three dropdowns. If one fails, the page still works with "All".
async function loadFilterOptions() {
  const yearSelect = form.elements.year;
  const thisYear = new Date().getFullYear();
  for (let y = thisYear; y > thisYear - 5; y--) yearSelect.append(el('option', { value: y }, y));

  try {
    const companies = await apiFetch('/companies');
    companies.forEach(c => form.elements.companyId.append(el('option', { value: c.id }, c.name)));
  } catch (err) { console.warn('Companies not loaded', err); }

  try {
    const courses = await apiFetch('/courses?size=50&sort=title,asc');
    courses.content.forEach(c => form.elements.courseId.append(el('option', { value: c.id }, c.title)));
  } catch (err) { console.warn('Courses not loaded', err); }
}

function buildQuery(page) {
  const data = new FormData(form);
  const params = new URLSearchParams();
  for (const key of ['companyId', 'courseId', 'year', 'minPackage']) {
    const value = (data.get(key) || '').toString().trim();
    if (value) params.set(key, value);
  }
  params.set('sort', data.get('sort') || 'placedOn,desc');
  params.set('page', page);
  params.set('size', PAGE_SIZE);
  return params.toString();
}

async function loadPlacements(page = 0) {
  const mine = ++requestCounter;               // ignore outdated responses
  setState(results, 'loading', 'Loading placements...');
  pager.replaceChildren();
  resultCount.textContent = '';
  try {
    const data = await apiFetch('/placements?' + buildQuery(page));
    if (mine !== requestCounter) return;
    render(data);
  } catch (err) {
    if (mine !== requestCounter) return;
    setState(results, 'error', err.message, () => loadPlacements(page));
  }
}

function companyCell(p) {
  const parts = [];
  if (isHttpUrl(p.companyLogoUrl)) {
    parts.push(el('img', { class: 'logo', src: p.companyLogoUrl, alt: '', width: '28', height: '28',
                           loading: 'lazy', onerror: (e) => e.currentTarget.remove() }));   // hide a broken logo
  }
  parts.push(p.companyName);
  return el('td', {}, el('span', { class: 'company' }, parts));
}

function row(p) {
  return el('tr', {},
    el('td', {}, p.studentName),
    companyCell(p),
    el('td', {}, p.jobTitle),
    el('td', {}, p.courseTitle || '-'),
    el('td', {}, formatLpa(p.packageLpa)),
    el('td', {}, formatDate(p.placedOn)));
}

function render(data) {
  if (data.content.length === 0) {
    setState(results, 'empty', 'No placements match your filters');
    return;
  }
  resultCount.textContent = `${data.totalElements} placement(s) found`;
  const headers = ['Student', 'Company', 'Role', 'Course', 'Package', 'Placed on'];
  results.replaceChildren(el('div', { class: 'table-wrap' },
    el('table', { class: 'data-table' },
      el('thead', {}, el('tr', {}, headers.map(h => el('th', { scope: 'col' }, h)))),
      el('tbody', {}, data.content.map(row)))));
  pager.replaceChildren(...buildPager(data, loadPlacements));
}

form.addEventListener('submit', (event) => { event.preventDefault(); loadPlacements(0); });
document.getElementById('resetBtn').addEventListener('click', () => { form.reset(); loadPlacements(0); });

loadPlacementStats(document.getElementById('stats'));
loadFilterOptions();
loadPlacements(0);