const welcome = document.getElementById('welcome');
const statsBox = document.getElementById('stats');
const enrollBox = document.getElementById('enrollments');
const examBox = document.getElementById('exams');
const resultBox = document.getElementById('results');

// Convenience only: the server checks the token and the role on every request anyway.
if (requireLogin('STUDENT')) {
  const user = getUser();
  welcome.textContent = 'Welcome, ' + (user ? user.fullName : 'student');
  loadDashboard();
}

async function loadDashboard() {
  [enrollBox, examBox, resultBox].forEach(box => setState(box, 'loading', 'Loading...'));
  statsBox.replaceChildren();

  // allSettled: one failing call never hides the other sections
  const [enr, exams, attempts] = await Promise.allSettled([
    apiFetch('/enrollments/my'),
    apiFetch('/exams'),
    apiFetch('/attempts/my')
  ]);

  renderStats(enr, exams, attempts);
  renderEnrollments(enr);
  renderExams(exams, attempts);
  renderResults(attempts);
}

const listOf = (r) => (r.status === 'fulfilled' && Array.isArray(r.value) ? r.value : null);

function showFailure(box, result) {
  const message = (result.reason && result.reason.message) || 'Something went wrong';
  setState(box, 'error', message, loadDashboard);
}

// ---------- stats ----------
function statTile(value, label) {
  return el('div', { class: 'card stat-card' }, el('strong', {}, value), el('span', { class: 'muted' }, label));
}

function renderStats(enr, exams, attempts) {
  const e = listOf(enr), x = listOf(exams), a = listOf(attempts);
  statsBox.replaceChildren(
    statTile(e ? e.filter(i => i.status === 'ACTIVE').length : '-', 'Active courses'),
    statTile(e ? e.filter(i => i.status === 'APPLIED').length : '-', 'Pending applications'),
    statTile(x ? x.length : '-', 'Exams available'),
    statTile(a ? a.filter(i => i.passed === true).length : '-', 'Passed attempts'));
}

// ---------- enrollments ----------
function compactEnrollment(e) {
  return el('article', { class: 'card' },
    el('div', { class: 'enrollment-head' },
      el('h3', { class: 'card-title' }, e.courseTitle), statusBadge(e.status)),
    el('p', { class: 'muted' }, `Batch ${e.batchCode}`),
    el('p', {}, 'Payable fee: ', el('strong', {}, formatMoney(e.payableFee))),
    el('a', { class: 'btn btn-small', href: 'my-enrollments.html' }, 'See progress'));
}

function renderEnrollments(result) {
  const list = listOf(result);
  if (!list) return showFailure(enrollBox, result);
  if (list.length === 0) {
    setState(enrollBox, 'empty', 'You have not applied to any batch yet.');
    enrollBox.firstChild.append(' ', el('a', { href: 'courses.html' }, 'Browse courses'));
    return;
  }
  enrollBox.replaceChildren(...list.slice(0, 3).map(compactEnrollment));    // newest first from the server
}

// ---------- exams ----------
function examCard(x, openAttemptId) {
  const href = openAttemptId
    ? 'exam.html?attemptId=' + encodeURIComponent(openAttemptId)
    : 'exam.html?examId=' + encodeURIComponent(x.id);
  return el('article', { class: 'card' },
    el('h3', { class: 'card-title' }, x.title),
    el('p', { class: 'muted' }, x.courseTitle),
    el('p', {}, `${x.durationMinutes} minutes - ${x.totalMarks} marks (pass: ${x.passingMarks})`),
    openAttemptId ? el('p', { class: 'offer' }, 'You have an attempt in progress') : null,
    el('a', { class: 'btn btn-small', href }, openAttemptId ? 'Resume exam' : 'Start exam'));
}

function renderExams(examsRes, attemptsRes) {
  const exams = listOf(examsRes);
  if (!exams) return showFailure(examBox, examsRes);
  if (exams.length === 0) {
    setState(examBox, 'empty', 'No exams yet. Exams unlock when you are an active or completed student of a course.');
    return;
  }
  const open = new Map();                       // examId -> attempt in progress
  (listOf(attemptsRes) || []).filter(a => a.status === 'IN_PROGRESS')
                             .forEach(a => open.set(a.examId, a.attemptId));
  examBox.replaceChildren(...exams.map(x => examCard(x, open.get(x.id))));
}

// ---------- results ----------
function resultRow(a) {
  const badge = a.passed
    ? el('span', { class: 'badge badge-alt' }, 'Passed')
    : el('span', { class: 'badge badge-bad' }, 'Failed');
  return el('tr', {},
    el('td', {}, a.examTitle),
    el('td', {}, formatDateTime(a.submittedAt)),
    el('td', {}, `${a.score ?? 0} / ${a.totalMarks}`),
    el('td', {}, [badge, a.status === 'EXPIRED' ? el('span', { class: 'muted' }, ' (time expired)') : null]),
    el('td', {}, el('a', { href: 'result.html?attemptId=' + encodeURIComponent(a.attemptId) }, 'View result')));
}

function renderResults(result) {
  const attempts = listOf(result);
  if (!attempts) return showFailure(resultBox, result);
  const finished = attempts.filter(a => a.status !== 'IN_PROGRESS');
  if (finished.length === 0) {
    setState(resultBox, 'empty', 'No results yet. Your scores appear here after you submit an exam.');
    return;
  }
  const headers = ['Exam', 'Submitted', 'Score', 'Result', 'Details'];
  resultBox.replaceChildren(el('div', { class: 'table-wrap' },
    el('table', { class: 'data-table' },
      el('thead', {}, el('tr', {}, headers.map(h => el('th', { scope: 'col' }, h)))),
      el('tbody', {}, finished.slice(0, 5).map(resultRow)))));
}