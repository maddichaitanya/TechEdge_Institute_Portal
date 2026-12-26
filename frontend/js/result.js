const attemptId = new URLSearchParams(window.location.search).get('attemptId');
const root = document.getElementById('result');
let data = null;

// Students see their own results, admins can open any. The server decides which.
if (requireLogin()) {
  if (!/^\d+$/.test(attemptId || '')) showProblem('This result link is not valid');
  else load();
}

function backHref() {
  const user = getUser();
  return user && user.role === 'ADMIN' ? 'index.html' : 'dashboard.html';
}

function showProblem(message, retry) {
  setState(root, 'error', message, retry);
  root.append(el('p', {}, el('a', { href: backHref() }, 'Go back')));
}

async function load() {
  setState(root, 'loading', 'Loading result...');
  try {
    data = await apiFetch(`/attempts/${attemptId}/result`);
    render();
  } catch (err) {
    if (err.status === 409) {
      // not submitted yet
      setState(root, 'empty', err.message);
      root.firstChild.append(' ', el('a', { href: 'exam.html?attemptId=' + encodeURIComponent(attemptId) }, 'Return to the exam'));
    } else if (err.status === 403 || err.status === 404) {
      showProblem(err.message);
    } else {
      showProblem(err.message, load);
    }
  }
}

function infoRows(pairs) {
  return pairs.flatMap(([label, value]) => [el('dt', {}, label), el('dd', {}, value)]);
}

function render() {
  const qs = data.questions;
  const correct = qs.filter(q => q.correct).length;
  const unanswered = qs.filter(q => q.selectedOptionId == null).length;
  const wrong = qs.length - correct - unanswered;
  const user = getUser();
  document.title = data.examTitle + ' - Result - TechEdge Institute';

  const filter = el('select', { id: 'filter', onchange: renderReview },
    el('option', { value: 'all' }, 'All questions'),
    el('option', { value: 'wrong' }, 'Wrong answers'),
    el('option', { value: 'unanswered' }, 'Not answered'),
    el('option', { value: 'correct' }, 'Correct answers'));

  root.replaceChildren(
    el('p', {}, el('a', { href: backHref() }, '\u2190 Back')),
    el('h1', {}, data.examTitle),
    user && user.role === 'ADMIN' ? el('p', { class: 'muted' }, 'Student: ' + data.studentName) : null,
    el('section', { class: 'card result-summary' },
      el('div', { class: 'result-score' },
        el('strong', {}, `${data.score} / ${data.totalMarks}`),
        el('span', { class: 'muted' }, `${data.percentage}%`),
        el('span', { class: 'badge ' + (data.passed ? 'badge-alt' : 'badge-bad') }, data.passed ? 'Passed' : 'Not passed')),
      data.status === 'EXPIRED'
        ? el('p', { class: 'alert alert-warn' },
            'Time ran out before this exam was submitted. Only answers saved before the deadline were counted.')
        : null,
      el('dl', { class: 'facts' }, ...infoRows([
        ['Correct', correct], ['Wrong', wrong], ['Not answered', unanswered],
        ['Started', formatDateTime(data.startedAt)], ['Finished', formatDateTime(data.submittedAt)]]))),
    el('h2', {}, 'Review your answers'),
    el('div', {}, el('label', { for: 'filter' }, 'Show'), filter),
    el('div', { id: 'review', class: 'list' }));
  renderReview();
}

function questionState(q) {
  if (q.selectedOptionId == null) return 'unanswered';
  return q.correct ? 'correct' : 'wrong';
}

function renderReview() {
  const wanted = document.getElementById('filter').value;
  const box = document.getElementById('review');
  const rows = data.questions.map((q, i) => ({ q, number: i + 1 }))
                             .filter(r => wanted === 'all' || questionState(r.q) === wanted);
  if (rows.length === 0) { setState(box, 'empty', 'No questions in this view'); return; }
  box.replaceChildren(...rows.map(r => reviewCard(r.q, r.number)));
}

function optionItem(o, q) {
  const mine = o.optionId === q.selectedOptionId;
  const right = o.optionId === q.correctOptionId;
  const tags = [];
  if (mine) tags.push(el('span', { class: 'badge ' + (right ? 'badge-alt' : 'badge-bad') }, 'Your answer'));
  if (right) tags.push(el('span', { class: 'badge badge-alt' }, 'Correct answer'));
  return el('li', { class: 'review-option' + (right ? ' is-correct' : '') + (mine && !right ? ' is-wrong' : '') },
    o.optionText, ' ', tags);
}

function reviewCard(q, number) {
  const state = questionState(q);
  const label = { correct: 'Correct', wrong: 'Wrong', unanswered: 'Not answered' }[state];
  const cls = { correct: 'badge-alt', wrong: 'badge-bad', unanswered: 'badge-warn' }[state];
  const earned = q.correct ? q.marks : 0;
  return el('article', { class: 'card' },
    el('div', { class: 'enrollment-head' },
      el('h3', { class: 'card-title' }, `Question ${number}`),
      el('span', { class: 'badge ' + cls }, `${label} (${earned}/${q.marks})`)),
    el('p', {}, q.questionText),
    el('ul', { class: 'review-options' }, q.options.map(o => optionItem(o, q))));
}