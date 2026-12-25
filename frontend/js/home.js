const featured = document.getElementById('featured');
const offersBox = document.getElementById('offers');
const testimonials = document.getElementById('testimonials');

document.getElementById('heroRegister').hidden = isLoggedIn();

// Each section loads on its own, so one failing call never blanks the whole page.
async function loadFeatured() {
  setState(featured, 'loading', 'Loading courses...');
  try {
    const data = await apiFetch('/courses?size=3&sort=fee,desc');
    if (data.content.length === 0) { setState(featured, 'empty', 'No courses are available yet'); return; }
    featured.replaceChildren(...data.content.map(courseCard));
  } catch (err) {
    setState(featured, 'error', err.message, loadFeatured);
  }
}

function offerSummary(o) {
  return el('article', { class: 'card' },
    el('span', { class: 'discount' }, `${o.discountPercent}% off`),
    el('h3', { class: 'card-title' }, o.title),
    o.description ? el('p', { class: 'muted' }, o.description) : null,
    o.couponCode ? el('p', {}, 'Code: ', el('code', { class: 'coupon' }, o.couponCode)) : null,
    el('p', { class: 'muted' }, `Valid until ${formatDate(o.validTo)}`));
}

async function loadOffers() {
  setState(offersBox, 'loading', 'Loading offers...');
  try {
    const offers = await apiFetch('/offers');
    if (offers.length === 0) { setState(offersBox, 'empty', 'No offers are running right now. Check back soon.'); return; }
    offersBox.replaceChildren(...offers.slice(0, 3).map(offerSummary));
  } catch (err) {
    setState(offersBox, 'error', err.message, loadOffers);
  }
}

function testimonialCard(f) {
  const rating = Math.max(0, Math.min(5, Number(f.rating) || 0));
  return el('figure', { class: 'card quote' },
    el('div', { class: 'stars', role: 'img', 'aria-label': `${rating} out of 5 stars` },
      '\u2605'.repeat(rating) + '\u2606'.repeat(5 - rating)),
    f.comments ? el('blockquote', {}, f.comments) : null,
    el('figcaption', {},
      el('strong', {}, f.studentName), ` - ${f.courseTitle}`,
      f.placedAt ? [el('br'), el('span', { class: 'badge badge-alt' }, `Placed at ${f.placedAt}`)] : null));
}

async function loadTestimonials() {
  setState(testimonials, 'loading', 'Loading reviews...');
  try {
    const data = await apiFetch('/feedback?size=3');
    if (data.content.length === 0) { setState(testimonials, 'empty', 'Student reviews will appear here soon.'); return; }
    testimonials.replaceChildren(...data.content.map(testimonialCard));
  } catch (err) {
    setState(testimonials, 'error', err.message, loadTestimonials);
  }
}

loadPlacementStats(document.getElementById('stats'));
loadFeatured();
loadOffers();
loadTestimonials();