// Entry point: sign-in gate, hash routing, one render() for the whole page, and click/input wiring.
import {
  addClub, attendanceStatus, clearFlag, configProblem, rejectAttendance, removeMembership, reviewEvent, revokePoints,
  session, setMembership, setOnline, signIn, signOutNow, startListening, stopListening, store, onStoreChange, undoChange,
  usingEmulators, watchSession,
} from './data.js';
import { esc, icon } from './ui.js';
import {
  exportOverview, exportTable, overlay, pageContent, sidebar, tableConfig, tableState, toast, topbar, ui,
} from './views.js';

const root = document.getElementById('app');
const PAGES = ['overview', 'events', 'attendance', 'users', 'clubs', 'bookings', 'ledger', 'changes'];
let signedIn = false;
let signInError = null;
let signingIn = false;
let lastEmail = usingEmulators ? 'office@scpd.example' : '';
let lastOverlay = null;
let returnFocusSelector = null;
let pendingRender = false;

function captureFocusTarget(el) {
  const trigger = el?.closest?.('a[href], button[data-act]');
  if (!trigger) return;
  if (trigger.tagName === 'A') {
    const href = trigger.getAttribute('href');
    if (href) returnFocusSelector = `a[href="${CSS.escape(href)}"]`;
  } else if (trigger.dataset.act) {
    const idPart = trigger.dataset.id ? `[data-id="${CSS.escape(trigger.dataset.id)}"]` : '';
    returnFocusSelector = `button[data-act="${CSS.escape(trigger.dataset.act)}"]${idPart}`;
  }
}

// ---- Rendering --------------------------------------------------------------------------------

function render(fromStore = false) {
  if (configProblem) { root.innerHTML = signInScreen(); return; }
  if (!signedIn) { lastOverlay = null; root.innerHTML = signInScreen(); return; }
  if (fromStore && document.activeElement?.tagName === 'SELECT') {
    pendingRender = true;
    return;
  }
  pendingRender = false;
  // Keep focus, caret and scroll across re-renders: the store re-renders the page whenever Firestore changes.
  const active = document.activeElement;
  const focusId = active?.id || null;
  const caret = focusId && 'selectionStart' in active ? [active.selectionStart, active.selectionEnd] : null;
  const scrolls = ['.content', '.drawer-body', '.dialog-body'].map((s) => document.querySelector(s)?.scrollTop ?? 0);
  const nextOverlay = ui.dialog ? `dialog:${ui.dialog.kind}:${ui.dialog.id ?? ''}` : ui.id ? `drawer:${ui.page}:${ui.id}` : null;
  const hasOverlay = Boolean(nextOverlay);
  const inertAttr = hasOverlay ? ' inert' : '';

  root.innerHTML = `<div class="screen">
    <a class="skip-link" href="#main-content">Skip to main content</a>
    <aside class="sidebar"${inertAttr}>${sidebar()}</aside>
    <div class="main"${inertAttr}>
      <header class="topbar">${topbar()}</header>
      <main id="main-content" class="content" tabindex="-1">${store.error ? `<div class="notice" role="alert">${esc(store.error)}</div>` : ''}${pageContent()}</main>
    </div>
    ${overlay()}
    ${toast()}
  </div>`;

  ['.content', '.drawer-body', '.dialog-body'].forEach((s, i) => { const el = document.querySelector(s); if (el) el.scrollTop = scrolls[i]; });
  if (nextOverlay && nextOverlay !== lastOverlay) {
    const panel = document.querySelector(ui.dialog ? '.dialog' : '.drawer');
    const first = panel?.querySelector('input:not([disabled]), textarea:not([disabled]), select:not([disabled]), button:not([disabled]):not([aria-label="Close"]), #dialog-heading, #drawer-heading');
    first?.focus();
  } else if (lastOverlay && !nextOverlay) {
    const backEl = (returnFocusSelector && document.querySelector(returnFocusSelector))
      || document.querySelector('#main-content h1, #main-content');
    returnFocusSelector = null;
    backEl?.focus();
  } else {
    const el = focusId && document.getElementById(focusId);
    if (el) {
      el.focus({ preventScroll: true });
      if (caret) try { el.setSelectionRange(...caret); } catch { /* selects have no caret */ }
    }
  }
  lastOverlay = nextOverlay;
}

function signInScreen() {
  const brand = `<div class="signin-brand"><div class="brand-logos">
    <img class="unm" src="/assets/unm-logo.svg" alt="University of Nottingham" width="96" height="35" />
    <div class="divider"></div>
    <img class="scpd" src="/assets/scpd-logo.png" alt="s-CPD" width="112" height="41" /></div></div>`;
  if (configProblem) {
    return `<div class="signin"><div class="signin-card">${brand}<h1>Backend console</h1><p class="notice" role="alert">${esc(configProblem)}</p></div></div>`;
  }
  return `<div class="signin"><form class="signin-card" id="signin">
    ${brand}
    <div><span class="eyebrow">s-CPD office</span><h1>Sign in to the backend console</h1></div>
    <div class="form-field"><label class="label" for="email">Office email</label>
      <input id="email" class="input" type="email" autocomplete="username" required value="${esc(lastEmail)}" /></div>
    <div class="form-field"><label class="label" for="password">Password</label>
      <input id="password" class="input" type="password" autocomplete="current-password" required /></div>
    ${(signInError || session.denied) ? `<p class="helper error" role="alert">${esc(signInError || session.denied)}</p>` : ''}
    <button class="btn primary full" type="submit" ${signingIn ? 'disabled' : ''}>${icon('login')}${signingIn ? 'Signing in' : 'Sign in'}</button>
    <p class="notice">Only accounts listed in <b>admins</b> can open the console. ${usingEmulators
    ? 'Connected to the local emulators: the seeded office account is office@scpd.example.'
    : 'Office access is granted in the Firebase console.'}</p>
  </form></div>`;
}

let toastTimer;
function say(text, error = false) {
  ui.toast = { text, error };
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => { ui.toast = null; render(); }, error ? 7000 : 4000);
}

// ---- Routing ----------------------------------------------------------------------------------

function route() {
  const [, page = 'overview', id] = location.hash.split('/');
  const next = PAGES.includes(page) ? page : 'overview';
  const nextId = id ? decodeURIComponent(id) : null;
  if (next !== ui.page || nextId !== ui.id) { ui.form = {}; ui.dialog = null; }
  ui.page = next;
  ui.id = nextId;
  ui.searchOpen = false;
  render();
}
const back = () => { location.hash = `#/${ui.page}`; };

// ---- Actions ----------------------------------------------------------------------------------

function errorText(e) {
  if (e?.code === 'permission-denied') return 'The security rules refused this change.';
  if (e?.code === 'unavailable') return 'Firebase is unreachable. Check the connection and try again.';
  return e?.message || 'Something went wrong.';
}

/** Runs one write. On success: clears the form, shows `ok`, then `after()`. On failure: shows why, where asked. */
async function run(write, { ok, errorKey, after }) {
  if (ui.busy) return;
  ui.busy = true;
  delete ui.form[errorKey];
  render();
  try {
    await write();
    ui.form = {};
    say(ok);
    after?.();
  } catch (e) {
    if (errorKey) ui.form[errorKey] = errorText(e); else say(errorText(e), true);
  } finally {
    ui.busy = false;
    render();
  }
}

function seat(key) {
  const [clubId, uid] = key.split('|');
  const current = store.members.get(clubId)?.get(uid) ?? {};
  return { clubId, uid, role: ui.form[`role-${key}`] ?? current.role, position: ui.form[`pos-${key}`] ?? current.position ?? '' };
}

const ACTIONS = {
  'sign-out': () => signOutNow(),
  help: () => { ui.dialog = { kind: 'help' }; },
  close: back,
  'close-dialog': () => { if (ui.dialog) ui.dialog = null; else back(); },
  'close-search': () => { ui.search = ''; ui.searchOpen = false; },
  export: () => (ui.page === 'overview' ? exportOverview() : exportTable(ui.page)),

  toggle: (d) => { const st = tableState(ui.page); st.toggle = d.id; st.page = 1; },
  sort: (d) => { const st = tableState(ui.page); if (st.sort === d.id) st.dir *= -1; else { st.sort = d.id; st.dir = 1; } },
  'sort-cycle': () => {
    const { sorts } = tableConfig(ui.page);
    const st = tableState(ui.page);
    const i = sorts.findIndex((s) => s.id === st.sort);
    st.sort = sorts[(Math.max(i, 0) + 1) % sorts.length].id;
    st.dir = 1;
  },
  page: (d) => { tableState(ui.page).page = Number(d.page); },
  filters: () => { const st = tableState(ui.page); st.filtersOpen = !st.filtersOpen; },
  'filters-clear': () => { const st = tableState(ui.page); st.club = ''; st.range = 'any'; st.page = 1; },
  select: (d) => { const s = tableState(ui.page).selected; if (s.has(d.id)) s.delete(d.id); else s.add(d.id); },
  'select-page': () => {
    const ids = [...document.querySelectorAll('[data-act="select"]')].map((b) => b.dataset.id);
    const s = tableState(ui.page).selected;
    const all = ids.every((id) => s.has(id));
    ids.forEach((id) => (all ? s.delete(id) : s.add(id)));
  },

  review: (d) => {
    const ok = { Approved: 'Event approved and published.', ChangesRequested: 'Changes requested. The club sees your feedback.', Rejected: 'Event rejected.' }[d.decision];
    return run(() => reviewEvent(d.id, d.decision, ui.form.feedback ?? ''), { ok, errorKey: 'reviewError', after: back });
  },
  'open-reject': (d) => { ui.dialog = { kind: 'reject', id: d.id }; ui.form = {}; },
  keep: (d) => run(() => clearFlag(d.id, ui.form.reason ?? ''), {
    ok: 'Attendance kept. The +3 is paid the next time the student opens the app.', errorKey: 'dialogError', after: back,
  }),
  reject: (d) => {
    const rec = store.attendance.get(d.id);
    return run(() => rejectAttendance(d.id, ui.form.reason ?? ''), {
      ok: 'Attendance invalidated and logged.', errorKey: 'dialogError',
      after: () => { ui.dialog = null; if (rec && attendanceStatus(rec) === 'Under review') back(); },
    });
  },
  'open-revoke': (d) => { ui.dialog = { kind: 'revoke', id: d.id }; ui.form = {}; },
  revoke: (d) => run(() => revokePoints(d.id, ui.form.reason ?? ''), {
    ok: 'Points revoked. A reversal entry was added.', errorKey: 'dialogError', after: () => { ui.dialog = null; },
  }),

  'seat-save': (d) => {
    const s = seat(d.key);
    return run(() => setMembership(s.clubId, s.uid, s.role, s.position, ui.form.note ?? ''), { ok: 'Club seat saved.' });
  },
  'seat-remove': (d) => {
    const s = seat(d.key);
    // A removal can be undone from the change log, so a plain confirm is enough here.
    if (!window.confirm('Remove this person from the club? They lose committee access the next time they sign in.')) return undefined;
    return run(() => removeMembership(s.clubId, s.uid, ui.form.note ?? ''), { ok: 'Removed from the club. Undo it from the change log.' });
  },
  'seat-add-user': (d) => {
    const clubId = ui.form['add-club'];
    if (!clubId) { say('Choose a club first.', true); return undefined; }
    return run(() => setMembership(clubId, d.id, ui.form['add-role'] ?? 'committee', ui.form['add-pos'] ?? '', ui.form.note ?? ''), { ok: 'Added to the club.' });
  },
  'seat-add-club': (d) => {
    const uid = ui.form['add-user'];
    if (!uid) { say('Choose a user first.', true); return undefined; }
    return run(() => setMembership(d.id, uid, ui.form['add-role'] ?? 'committee', ui.form['add-pos'] ?? '', ui.form.note ?? ''), { ok: 'Committee account added.' });
  },
  undo: (d) => run(() => undoChange(d.id), { ok: 'Change undone. The undo is logged too.' }),

  'add-club': () => { ui.dialog = { kind: 'add-club' }; ui.form = {}; },
  'create-club': () => {
    const id = (ui.form['club-id'] ?? '').trim().toLowerCase();
    return run(() => addClub(id, ui.form['club-name'] ?? '', ui.form['club-contact'] ?? ''), {
      ok: 'Club added.', errorKey: 'dialogError', after: () => { ui.dialog = null; location.hash = `#/clubs/${encodeURIComponent(id)}`; },
    });
  },
};

root.addEventListener('click', (ev) => {
  const link = ev.target.closest('a[href^="#/"]');
  if (link && link.getAttribute('href').split('/').length >= 3) captureFocusTarget(link);
  const st = ui.page !== 'overview' ? tableState(ui.page) : null;
  if (st?.filtersOpen && !ev.target.closest('.filters-wrap')) {
    st.filtersOpen = false;
    if (!ev.target.closest('[data-act]')) { render(); return; }
  }
  const target = ev.target.closest('[data-act]');
  if (!target || target.tagName === 'SELECT') {
    if (ui.searchOpen && !ev.target.closest('.global-search')) { ui.searchOpen = false; render(); }
    return;
  }
  const fn = ACTIONS[target.dataset.act];
  if (!fn) return;
  if (!ui.dialog && !ui.id && ['open-reject', 'open-revoke', 'add-club', 'help'].includes(target.dataset.act)) {
    captureFocusTarget(target);
  }
  if (target.tagName === 'BUTTON' || target.classList.contains('scrim')) ev.preventDefault();
  const result = fn(target.dataset);
  if (!(result instanceof Promise)) render();
});

root.addEventListener('input', (ev) => {
  const t = ev.target;
  if (t.id === 'gsearch') { ui.search = t.value; ui.searchOpen = true; render(); return; }
  if (t.id?.startsWith('q-')) { const st = tableState(ui.page); st.q = t.value; st.page = 1; render(); return; }
  if (t.hasAttribute('data-bind')) ui.form[t.id] = t.value; // stored only: re-rendering on every key would be wasteful
});

root.addEventListener('change', (ev) => {
  const t = ev.target;
  const st = ui.page !== 'overview' ? tableState(ui.page) : null;
  if (t.dataset.act === 'filter-club') { st.club = t.value; st.page = 1; render(); return; }
  if (t.dataset.act === 'filter-range') { st.range = t.value; st.page = 1; render(); return; }
  if (t.hasAttribute('data-bind')) ui.form[t.id] = t.value;
  if (pendingRender && t.tagName === 'SELECT') render();
});

root.addEventListener('focusout', (ev) => {
  if (pendingRender && ev.target?.tagName === 'SELECT') setTimeout(() => { if (pendingRender) render(); }, 0);
});

root.addEventListener('focusin', (ev) => {
  if (ev.target.id === 'gsearch' && ui.search.trim() && !ui.searchOpen) { ui.searchOpen = true; render(); }
});

root.addEventListener('submit', async (ev) => {
  if (ev.target.id !== 'signin') return;
  ev.preventDefault();
  lastEmail = document.getElementById('email').value.trim();
  const password = document.getElementById('password').value;
  signingIn = true; signInError = null; render();
  try {
    await signIn(lastEmail, password);
  } catch (e) {
    signInError = ['auth/invalid-credential', 'auth/wrong-password', 'auth/user-not-found', 'auth/invalid-email'].includes(e.code)
      ? 'Email or password is wrong.' : errorText(e);
  } finally {
    signingIn = false;
    if (!signedIn) render();
  }
});

document.addEventListener('keydown', (ev) => {
  if (!signedIn) return;
  if (ui.searchOpen && (ev.key === 'ArrowDown' || ev.key === 'ArrowUp')) {
    const items = [...document.querySelectorAll('#gsearch-list [role="option"]')];
    if (items.length) {
      ev.preventDefault();
      const idx = items.indexOf(document.activeElement);
      const next = ev.key === 'ArrowDown'
        ? items[idx < 0 ? 0 : (idx + 1) % items.length]
        : idx <= 0 ? document.getElementById('gsearch') : items[idx - 1];
      next?.focus();
      return;
    }
  }
  const typing = /^(INPUT|TEXTAREA|SELECT)$/.test(document.activeElement?.tagName);
  if (ev.key === '/' && !typing && !ui.dialog && !ui.id) { ev.preventDefault(); document.getElementById('gsearch')?.focus(); return; }
  if (ev.key !== 'Escape') return;
  if (ui.searchOpen) { ui.searchOpen = false; document.getElementById('gsearch')?.blur(); render(); return; }
  const st = ui.page !== 'overview' ? tableState(ui.page) : null;
  if (st?.filtersOpen) { st.filtersOpen = false; render(); return; }
  if (ui.dialog) { ui.dialog = null; render(); return; }
  if (ui.id) back();
});

// ---- Start ------------------------------------------------------------------------------------

window.addEventListener('hashchange', route);
window.addEventListener('online', () => setOnline(true));
window.addEventListener('offline', () => setOnline(false));
onStoreChange(() => render(true));
if (!configProblem) {
  watchSession((user) => {
    signedIn = !!user;
    if (user) startListening(); else { stopListening(); ui.tables = {}; }
    route();
  });
}
render();
