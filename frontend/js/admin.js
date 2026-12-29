const TABS = [];

// Each tab file calls this once. init(panel) runs the first time its tab is opened.
function registerTab(tab) { TABS.push(tab); }

function fromHash() { return window.location.hash.slice(1); }

function selectTab(id, updateHash = true) {
  const tab = TABS.find(t => t.id === id) || TABS[0];
  if (!tab) return;
  TABS.forEach((t) => {
    const on = t === tab;
    t.button.setAttribute('aria-selected', String(on));
    t.button.tabIndex = on ? 0 : -1;
    t.panel.hidden = !on;
  });
  if (!tab.started) { tab.started = true; tab.init(tab.panel); }     // load a tab only when it is opened
  if (updateHash) history.replaceState(null, '', '#' + tab.id);      // a reload keeps the same tab
}

// Arrow keys, Home and End move between tabs
function onTabKey(event) {
  const keys = ['ArrowRight', 'ArrowLeft', 'Home', 'End'];
  if (!keys.includes(event.key)) return;
  event.preventDefault();
  const current = TABS.findIndex(t => t.button === document.activeElement);
  let next = current;
  if (event.key === 'ArrowRight') next = (current + 1) % TABS.length;
  if (event.key === 'ArrowLeft') next = (current - 1 + TABS.length) % TABS.length;
  if (event.key === 'Home') next = 0;
  if (event.key === 'End') next = TABS.length - 1;
  selectTab(TABS[next].id);
  TABS[next].button.focus();
}

function bootAdmin() {
  // Convenience only: the server checks the token and the ADMIN role on every request anyway.
  if (!requireLogin('ADMIN')) return;
  const tabList = document.getElementById('tabs');
  const panels = document.getElementById('panels');

  TABS.forEach((tab) => {
    tab.button = el('button', {
      class: 'tab', role: 'tab', type: 'button', id: 'tab-' + tab.id,
      'aria-controls': 'panel-' + tab.id, 'aria-selected': 'false', tabindex: '-1',
      onclick: () => selectTab(tab.id)
    }, tab.label);
    tab.panel = el('section', { id: 'panel-' + tab.id, role: 'tabpanel',
                                'aria-labelledby': 'tab-' + tab.id, hidden: true });
    tabList.append(tab.button);
    panels.append(tab.panel);
  });

  tabList.addEventListener('keydown', onTabKey);
  window.addEventListener('hashchange', () => selectTab(fromHash(), false));
  selectTab(fromHash(), false);
}

// All courses an admin may attach things to. The server filters nothing, so we keep only active ones.
async function loadActiveCourses() {
  const data = await apiFetch('/courses/all?size=100&sort=title,asc');
  return data.content.filter(c => c.active);
}
document.addEventListener('DOMContentLoaded', bootAdmin);
