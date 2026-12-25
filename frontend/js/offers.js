const root = document.getElementById('offers');
let timerId = null;
let reloaded = false;

// An offer valid "to" a date is usable until the end of that day.
// The countdown is only a display. The SERVER decides which offers are live.
function timeLeft(isoDate) {
  const [y, m, d] = isoDate.split('-').map(Number);
  const ms = new Date(y, m - 1, d, 23, 59, 59).getTime() - Date.now();
  return ms > 0 ? ms : null;
}

function formatLeft(ms) {
  const s = Math.floor(ms / 1000);
  const pad = (n) => String(n).padStart(2, '0');
  return `${Math.floor(s / 86400)}d ${pad(Math.floor((s % 86400) / 3600))}h ${pad(Math.floor((s % 3600) / 60))}m ${pad(s % 60)}s left`;
}

function tick() {
  let anyEnded = false;
  document.querySelectorAll('[data-valid-to]').forEach((node) => {
    const left = timeLeft(node.dataset.validTo);
    if (left === null) {
      node.textContent = 'This offer has ended';
      node.closest('.card')?.classList.add('ended');
      anyEnded = true;
    } else {
      node.textContent = formatLeft(left);
    }
  });
  // ask the server once, so an ended offer disappears from the list
  if (anyEnded && !reloaded) { reloaded = true; setTimeout(loadOffers, 2000); }
}

async function copyCode(code, button) {
  try {
    await navigator.clipboard.writeText(code);
    button.textContent = 'Copied';
  } catch (e) {
    button.textContent = 'Select the code and press Ctrl+C';
  }
  setTimeout(() => { button.textContent = 'Copy code'; }, 2500);
}

function offerCard(o) {
  return el('article', { class: 'card' },
    el('span', { class: 'discount' }, `${o.discountPercent}% off`),
    el('h2', { class: 'card-title' }, o.title),
    o.description ? el('p', {}, o.description) : null,
    o.couponCode
      ? el('div', { class: 'code-row' },
          el('code', { class: 'coupon' }, o.couponCode),
          el('button', { class: 'btn btn-small btn-secondary', type: 'button',
                         onclick: (e) => copyCode(o.couponCode, e.currentTarget) }, 'Copy code'))
      : null,
    el('p', { class: 'muted' }, `Valid ${formatDate(o.validFrom)} to ${formatDate(o.validTo)}`),
    el('p', { class: 'countdown', role: 'timer', 'data-valid-to': o.validTo }, ''),
    el('a', { class: 'btn btn-small', href: 'courses.html' }, 'Browse courses'));
}

async function loadOffers() {
  clearInterval(timerId);
  setState(root, 'loading', 'Loading offers...');
  try {
    const offers = await apiFetch('/offers');
    if (offers.length === 0) {
      setState(root, 'empty', 'No offers are running right now. Please check back soon.');
      return;
    }
    root.replaceChildren(...offers.map(offerCard));
    tick();
    timerId = setInterval(tick, 1000);
  } catch (err) {
    setState(root, 'error', err.message, loadOffers);
  }
}

loadOffers();