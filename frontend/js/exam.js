const params = new URLSearchParams(window.location.search);
const examIdParam = params.get('examId');
const attemptIdParam = params.get('attemptId');
const root = document.getElementById('exam');

const AUTOSAVE_MS = 30000;      // the brief: autosave every 30 seconds
const RESYNC_MS = 120000;       // ask the server for the real time left every 2 minutes
const SAVE_DELAY_MS = 800;      // ...and shortly after each selection
const LAST_STRETCH_MS = 15000;  // in the last 15 seconds, save instantly

const ui = {};                  // references to elements we update
let attempt = null;             // what the server sent when the attempt started or resumed
let answers = new Map();        // questionId -> chosen optionId (or null)
let pending = new Map();        // changes the server has not confirmed yet
let currentIndex = 0;
let endAt = 0;                  // moment (on the browser's stopwatch) when time runs out
let finished = false;
let saving = false;
let saveTimer = null, tickTimer = null, autosaveTimer = null, resyncTimer = null;
let warned5 = false, warned1 = false;

const pad = (n) => String(n).padStart(2, '0');
const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

if (requireLogin('STUDENT')) init();

function init() {
  if (/^\d+$/.test(attemptIdParam || '')) resume(attemptIdParam);
  else if (/^\d+$/.test(examIdParam || '')) showIntro(examIdParam);
  else showProblem('This exam link is not valid');
}

function showProblem(message, retry) {
  setState(root, 'error', message, retry);
  root.append(el('p', {}, el('a', { href: 'dashboard.html' }, 'Back to the dashboard')));
}

// ---------------- intro screen (the clock has NOT started yet) ----------------

async function showIntro(examId) {
  setState(root, 'loading', 'Loading exam...');
  try {
    const x = await apiFetch('/exams/' + examId);
    document.title = x.title + ' - TechEdge Institute';
    const startBtn = el('button', { class: 'btn', type: 'button',
                                    onclick: (e) => startExam(examId, e.currentTarget) }, 'Start exam');
    root.replaceChildren(
      el('h1', {}, x.title),
      el('p', { class: 'muted' }, x.courseTitle),
      el('dl', { class: 'facts' },
        el('dt', {}, 'Time allowed'), el('dd', {}, `${x.durationMinutes} minutes`),
        el('dt', {}, 'Total marks'), el('dd', {}, x.totalMarks),
        el('dt', {}, 'Passing marks'), el('dd', {}, x.passingMarks)),
      el('h2', {}, 'Before you start'),
      el('ul', { class: 'rules' },
        el('li', {}, 'The timer starts when you click Start and keeps running, even if you close this page.'),
        el('li', {}, 'Your answers are saved automatically while you work.'),
        el('li', {}, 'If you refresh or lose your connection, open the exam again from your dashboard to continue.'),
        el('li', {}, 'When the time ends, the exam is submitted for you. Only answers saved before the deadline count.'),
        el('li', {}, 'There is no negative marking. Unanswered questions score zero.')),
      el('div', { id: 'startError', class: 'alert', role: 'alert', hidden: true }),
      el('div', { class: 'hero-actions' }, startBtn,
        el('a', { class: 'btn btn-secondary', href: 'dashboard.html' }, 'Back to dashboard')));
  } catch (err) {
    if (err.status === 404) showProblem('This exam does not exist or is not active');
    else showProblem(err.message, () => showIntro(examId));
  }
}

async function startExam(examId, button) {
  const errorBox = document.getElementById('startError');
  errorBox.hidden = true;
  button.disabled = true;
  button.textContent = 'Starting...';
  try {
    const data = await apiFetch(`/exams/${examId}/attempts`, { method: 'POST' });
    // From now on a refresh RESUMES this attempt instead of trying to start a new one
    history.replaceState(null, '', 'exam.html?attemptId=' + data.attemptId);
    begin(data);
  } catch (err) {
    errorBox.replaceChildren(err.message);
    const m = /attempt id (\d+)/i.exec(err.message || '');
    if (m) errorBox.append(' ', el('a', { href: 'exam.html?attemptId=' + m[1] }, 'Resume your attempt'));
    errorBox.hidden = false;
    button.disabled = false;
    button.textContent = 'Start exam';
  }
}

async function resume(attemptId) {
  setState(root, 'loading', 'Loading your exam...');
  try {
    begin(await apiFetch('/attempts/' + attemptId));
  } catch (err) {
    if (err.status === 409) { goToResult(attemptId); return; }       // already submitted, or time ran out
    if (err.status === 403 || err.status === 404) { showProblem(err.message); return; }
    showProblem(err.message, () => resume(attemptId));
  }
}

function goToResult(attemptId) {
  finished = true;
  window.location.href = 'result.html?attemptId=' + (attemptId || attempt.attemptId);
}

// ---------------- the clock ----------------

// "2026-12-20T10:15:30.123456" -> milliseconds. Both times come from the SERVER, in the same
// format, so only their DIFFERENCE matters. The browser clock is never trusted.
function parseServerTime(text) {
  const m = /^(\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2})(?:\.(\d+))?/.exec(text);
  const ms = m[2] ? Number(m[2].slice(0, 3).padEnd(3, '0')) : 0;
  return new Date(m[1]).getTime() + ms;
}

// Time left = expiresAt - serverTime (both from the server). We count it down with
// performance.now(), a stopwatch that ignores changes to the computer's date and time.
function syncClock(data) {
  endAt = performance.now() + (parseServerTime(data.expiresAt) - parseServerTime(data.serverTime));
}

const remainingMs = () => endAt - performance.now();

function showBanner(message) {
  ui.notice.textContent = message;     // visible text, not colour alone
  ui.notice.hidden = false;
}

function tick() {
  if (finished) return;
  const ms = remainingMs();
  if (ms <= 0) { timeIsUp(); return; }
  const s = Math.ceil(ms / 1000);
  ui.timer.textContent = `${pad(Math.floor(s / 60))}:${pad(s % 60)}`;
  ui.timerBox.classList.toggle('timer-low', ms <= 300000);
  if (ms <= 300000 && !warned5) { warned5 = true; showBanner('Five minutes left.'); }
  if (ms <= 60000 && !warned1) { warned1 = true; showBanner('One minute left.'); }
}

// A sleeping laptop can pause the stopwatch. So when the tab comes back, and every 2 minutes,
// ask the server how much time is really left. If time ran out, the server answers 409.
async function resync() {
  if (finished) return;
  try {
    syncClock(await apiFetch('/attempts/' + attempt.attemptId));
  } catch (err) {
    if (err.status === 409) goToResult();
  }
}

function stopTimers() {
  clearTimeout(saveTimer); clearInterval(tickTimer); clearInterval(autosaveTimer); clearInterval(resyncTimer);
}

// ---------------- building the page ----------------

function begin(data) {
  attempt = data;
  document.title = data.examTitle + ' - TechEdge Institute';
  answers = new Map();
  pending = new Map();
  data.savedAnswers.forEach(a => answers.set(a.questionId, a.selectedOptionId));
  syncClock(data);
  buildLayout();
  showQuestion(0);

  tick();
  tickTimer = setInterval(tick, 250);
  autosaveTimer = setInterval(flush, AUTOSAVE_MS);
  resyncTimer = setInterval(resync, RESYNC_MS);
  document.addEventListener('visibilitychange', () => {
    if (document.visibilityState === 'visible') resync();
  });
}

function buildLayout() {
  ui.timer = el('strong', { class: 'timer', role: 'timer' }, '--:--');
  ui.timerBox = el('div', { class: 'timer-box' }, 'Time left: ', ui.timer);
  ui.save = el('span', { class: 'muted' }, 'All answers saved');
  ui.notice = el('div', { class: 'alert alert-warn exam-notice', role: 'status', hidden: true });
  ui.panel = el('section', { class: 'question-panel' });
  ui.nav = el('div', { class: 'q-nav', role: 'group', 'aria-label': 'Question navigator' });
  ui.progress = el('p', { class: 'muted' });
  ui.submit = el('button', { class: 'btn', type: 'button', onclick: onSubmitClick }, 'Submit exam');

  root.replaceChildren(
    el('div', { class: 'exam-bar' },
      el('div', {}, el('strong', {}, attempt.examTitle), el('div', {}, ui.save)),
      ui.timerBox),
    ui.notice,
    el('div', { class: 'exam-layout' },
      ui.panel,
      el('aside', { class: 'exam-side' },
        el('h2', { class: 'side-title' }, 'Questions'),
        ui.progress, ui.nav,
        el('p', { class: 'muted' }, 'Filled = answered. Outlined = current question.'),
        ui.submit)));
}

function showQuestion(i) {
  currentIndex = i;
  const q = attempt.questions[i];
  const chosen = answers.get(q.questionId);
  const last = attempt.questions.length - 1;

  const options = q.options.map(o => el('label', { class: 'option' },
    el('input', { type: 'radio', name: 'q' + q.questionId, value: o.optionId,
                  checked: chosen === o.optionId,
                  onchange: () => choose(q.questionId, o.optionId) }),
    el('span', {}, o.optionText)));

  ui.panel.replaceChildren(
    el('p', { class: 'muted' },
      `Question ${i + 1} of ${attempt.questions.length} - ${q.marks} mark${q.marks === 1 ? '' : 's'}`),
    el('fieldset', { class: 'q-fieldset' }, el('legend', { class: 'q-text' }, q.questionText), ...options),
    el('div', { class: 'q-actions' },
      el('button', { class: 'btn btn-secondary', type: 'button', disabled: i === 0,
                     onclick: () => showQuestion(i - 1) }, 'Previous'),
      el('button', { class: 'btn btn-secondary', type: 'button', disabled: chosen == null,
                     onclick: () => clearChoice(q.questionId) }, 'Clear answer'),
      el('button', { class: 'btn', type: 'button', disabled: i === last,
                     onclick: () => showQuestion(i + 1) }, 'Next')));
  renderNav();
}

function renderNav() {
  ui.nav.replaceChildren(...attempt.questions.map((q, i) => {
    const answered = answers.get(q.questionId) != null;
    return el('button', {
      type: 'button',
      class: 'q-btn' + (answered ? ' answered' : '') + (i === currentIndex ? ' current' : ''),
      'aria-label': `Question ${i + 1}, ${answered ? 'answered' : 'not answered'}`,
      'aria-current': i === currentIndex ? 'true' : null,
      onclick: () => showQuestion(i)
    }, i + 1);
  }));
  const done = attempt.questions.filter(q => answers.get(q.questionId) != null).length;
  ui.progress.textContent = `${done} of ${attempt.questions.length} answered`;
}

// ---------------- choosing and saving ----------------

function choose(questionId, optionId) {
  answers.set(questionId, optionId);
  pending.set(questionId, optionId);
  renderNav();
  scheduleSave();
}

function clearChoice(questionId) {
  answers.set(questionId, null);
  pending.set(questionId, null);
  showQuestion(currentIndex);
  scheduleSave();
}

function setSaveStatus(text, bad) {
  ui.save.textContent = text;
  ui.save.className = bad ? 'save-bad' : 'muted';
}

function scheduleSave() {
  setSaveStatus('Saving...');
  clearTimeout(saveTimer);
  saveTimer = setTimeout(flush, remainingMs() < LAST_STRETCH_MS ? 0 : SAVE_DELAY_MS);
}

// Sends only what changed. Re-sending an answer is safe: the server replaces it (idempotent).
async function flush() {
  if (finished || saving || pending.size === 0) return;
  saving = true;
  const batch = new Map(pending);
  const payload = [...batch].map(([questionId, selectedOptionId]) => ({ questionId, selectedOptionId }));
  let again = false;
  try {
    await apiFetch(`/attempts/${attempt.attemptId}/answers`,
                   { method: 'PUT', body: JSON.stringify({ answers: payload }) });
    // forget a change only if the student has not changed that answer again while we were saving
    batch.forEach((value, questionId) => { if (pending.get(questionId) === value) pending.delete(questionId); });
    again = pending.size > 0;
    setSaveStatus(again ? 'Saving...' : 'All answers saved');
  } catch (err) {
    if (err.status === 409) { goToResult(); return; }                  // the server already closed the attempt
    setSaveStatus('Not saved yet. Will retry...', true);               // the 30-second autosave tries again
  } finally {
    saving = false;
  }
  if (again && !finished) flush();
}

// Warn before leaving with answers the server does not have yet
window.addEventListener('beforeunload', (event) => {
  if (!finished && pending.size > 0) { event.preventDefault(); event.returnValue = ''; }
});

// ---------------- submitting ----------------

function allAnswersPayload() {
  return [...answers].map(([questionId, selectedOptionId]) => ({ questionId, selectedOptionId }));
}

// true = the exam is closed on the server and we are leaving for the result page
async function sendSubmit() {
  try {
    await apiFetch(`/attempts/${attempt.attemptId}/submit`,
                   { method: 'POST', body: JSON.stringify({ answers: allAnswersPayload() }) });
  } catch (err) {
    if (err.status !== 409) return false;     // 409 = already closed on the server, which is fine
  }
  finished = true;
  stopTimers();
  goToResult();
  return true;
}

async function onSubmitClick() {
  const unanswered = attempt.questions.filter(q => answers.get(q.questionId) == null).length;
  const text = unanswered > 0
    ? `You have ${unanswered} unanswered question(s). Submit anyway?`
    : 'Submit your exam now? You cannot change your answers afterwards.';
  if (!window.confirm(text)) return;

  ui.submit.disabled = true;
  ui.submit.textContent = 'Submitting...';
  if (!(await sendSubmit())) {
    showBanner('Could not submit. Check your connection and press Submit again.');
    ui.submit.disabled = false;
    ui.submit.textContent = 'Submit exam';
  }
}

// At zero the exam is submitted for the student. The server compares its OWN clock, so this
// late submission counts the answers already saved and marks the attempt EXPIRED.
async function timeIsUp() {
  if (finished) return;
  finished = true;
  stopTimers();
  ui.timer.textContent = '00:00';
  showBanner('Time is up. Submitting your exam...');
  root.querySelectorAll('input, button').forEach(node => { node.disabled = true; });
  while (!(await sendSubmit())) {
    showBanner('Could not submit yet. Retrying in 5 seconds...');
    await sleep(5000);
  }
}