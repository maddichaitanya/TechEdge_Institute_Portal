const courseId = new URLSearchParams(window.location.search).get('id');
const root = document.getElementById('detail');
const statusBox = document.getElementById('enrolStatus');

const user = getUser();
const isStudent = isLoggedIn() && user && user.role === 'STUDENT';
const isAdmin = isLoggedIn() && user && user.role === 'ADMIN';

function loginUrl() {
  return 'login.html?next=' + encodeURIComponent('course-detail.html?id=' + courseId);
}

async function loadCourse() {
  if (!/^\d+$/.test(courseId || '')) {
    setState(root, 'error', 'This course link is not valid');
    return;
  }
  setState(root, 'loading', 'Loading course...');
  try {
    const c = await apiFetch('/courses/' + courseId);
    document.title = c.title + ' - TechEdge Institute';
    render(c);
  } catch (err) {
    if (err.status === 404) setState(root, 'empty', 'This course does not exist or is no longer offered');
    else setState(root, 'error', err.message, loadCourse);
  }
}

function render(c) {
  const hasDiscount = c.discountedFee !== null && c.discountedFee !== undefined;
  root.replaceChildren(
    el('section', {},
      el('div', { class: 'badges' },
        el('span', { class: 'badge' }, titleCase(c.category)),
        el('span', { class: 'badge badge-alt' }, titleCase(c.level))),
      el('h1', {}, c.title),
      el('p', { class: 'muted' }, `${c.code} - ${c.durationWeeks} weeks`),
      el('p', {}, c.description || 'A description will be added soon.'),
      el('p', { class: 'price' },
        hasDiscount
          ? [el('span', { class: 'price-old' }, formatMoney(c.fee)), ' ', el('strong', {}, formatMoney(c.discountedFee))]
          : el('strong', {}, formatMoney(c.fee)))),
    offersSection(c),
    topicsSection(c),
    batchesSection(c));
}

function offersSection(c) {
  if (c.offers.length === 0) return null;
  return el('section', { class: 'detail-section' },
    el('h2', {}, 'Offers running now'),
    el('ul', { class: 'offer-list' },
      c.offers.map(o => el('li', {},
        el('strong', {}, o.title), `: ${o.discountPercent}% off. Use code `,
        el('code', { class: 'coupon' }, o.couponCode),
        `, valid until ${formatDate(o.validTo)}`))));
}

function topicsSection(c) {
  return el('section', { class: 'detail-section' },
    el('h2', {}, 'Syllabus'),
    c.topics.length === 0
      ? el('p', { class: 'muted' }, 'The syllabus will be published soon.')
      : el('ol', { class: 'topic-list' }, c.topics.map(t => el('li', {}, t.title))));   // already sorted by the server
}

function batchesSection(c) {
  const parts = [el('h2', {}, 'Batches')];

  if (!isLoggedIn()) {
    parts.push(el('p', { class: 'muted' }, el('a', { href: loginUrl() }, 'Log in'), ' as a student to apply to a batch.'));
  } else if (isAdmin) {
    parts.push(el('p', { class: 'muted' }, 'Admins cannot apply to batches.'));
  } else if (isStudent) {
    parts.push(el('div', { class: 'coupon-box' },
      el('label', { for: 'coupon' }, 'Coupon code (optional)'),
      el('input', { id: 'coupon', type: 'text', maxlength: '30',
                    placeholder: c.offers.length ? c.offers[0].couponCode : null }),
      el('span', { class: 'hint' }, 'Leave empty to get the best live offer automatically.')));
  }

  if (c.batches.length === 0) {
    parts.push(el('div', { class: 'state state-empty' }, 'No batches are scheduled right now. Please check back soon.'));
  } else {
    parts.push(el('div', { class: 'grid' }, c.batches.map(batchCard)));
  }
  return el('section', { class: 'detail-section' }, parts);
}

function batchCard(b) {
  const full = b.availableSeats <= 0;
  const low = !full && b.availableSeats <= 5;
  return el('article', { class: 'card' },
    el('div', { class: 'badges' },
      el('span', { class: 'badge' }, titleCase(b.status)),
      el('span', { class: 'badge badge-alt' }, titleCase(b.mode))),
    el('h3', { class: 'card-title' }, b.batchCode),
    el('p', {}, `${formatDate(b.startDate)} to ${formatDate(b.endDate)}`),
    el('p', { class: 'muted' }, `${b.timing || 'Timing to be announced'} - ${b.trainerName || 'Trainer to be announced'}`),
    el('p', { class: 'seats' + (full || low ? ' seats-low' : '') },
      full ? 'Batch full' : `${b.availableSeats} of ${b.totalSeats} seats left`),
    applyButton(b, full));
}

function applyButton(b, full) {
  if (isAdmin) return null;
  if (full) return el('button', { class: 'btn btn-small', type: 'button', disabled: true }, 'Batch full');
  return el('button', { class: 'btn btn-small', type: 'button',
                        onclick: (e) => apply(b, e.currentTarget) }, 'Apply to this batch');
}

function showStatus(kind, message) {
  statusBox.className = kind === 'success' ? 'alert alert-success' : 'alert';
  statusBox.textContent = message;
  statusBox.hidden = false;
  statusBox.scrollIntoView({ behavior: 'smooth', block: 'center' });
}

async function apply(batch, button) {
  if (!isLoggedIn()) {
    window.location.href = loginUrl();            // log in first, then come straight back here
    return;
  }
  const coupon = document.getElementById('coupon')?.value.trim();
  const body = { batchId: batch.id };
  if (coupon) body.couponCode = coupon;

  statusBox.hidden = true;
  const label = button.textContent;
  button.disabled = true;
  button.textContent = 'Applying...';
  try {
    const e = await apiFetch('/enrollments', { method: 'POST', body: JSON.stringify(body) });
    showStatus('success',
      `Application submitted for ${e.batchCode}. Payable fee: ${formatMoney(e.payableFee)}` +
      (e.appliedOffer ? ` (${e.appliedOffer})` : '') +
      '. An admin will review it; your seat is held only after approval.');
    button.textContent = 'Applied';               // stays disabled
  } catch (err) {
    showStatus('error', err.message);             // for example: Already applied / Coupon is not valid
    button.disabled = false;
    button.textContent = label;
  }
}

loadCourse();