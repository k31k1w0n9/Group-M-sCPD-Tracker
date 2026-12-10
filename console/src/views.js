// Screens B1-B10 as HTML strings. main.js renders them and routes clicks (data-act / data-go) to data.js.
import {
  POINTS_PER_EVENT, ROLES, accountRole, attendanceStatus, awardOf, clubName, membershipsOf, ms, reversalOf, roleName, session,
  statusLabel, store, usingEmulators, userName,
} from './data.js';
import {
  canUndoEntry, effectiveBookingStatus, eventsThisWeek, oldestWaitDays,
} from './logic.js';
import {
  badge, dayKey, downloadCsv, esc, fmtDate, fmtDay, fmtNum, fmtTime, fmtWhen, icon, initials, signed,
} from './ui.js';

export const PAGE_SIZE = 8;
export const ui = {
  page: 'overview', id: null, tables: {}, dialog: null, form: {}, search: '', searchOpen: false, toast: null, busy: false,
};
export const tableState = (key) => (ui.tables[key] ??= {
  toggle: 'all', q: '', page: 1, sort: null, dir: 1, filtersOpen: false, club: '', range: 'any', selected: new Set(),
});
const val = (id, fallback = '') => esc(ui.form[id] ?? fallback);
const DAY = 86_400_000;

// ---- Shell ------------------------------------------------------------------------------------

const NAV = [
  { group: null, items: [{ page: 'overview', icon: 'space_dashboard', label: 'Overview' }] },
  { group: 'Collections', items: [
    { page: 'events', icon: 'event', label: 'Events', count: () => pendingEvents().length },
    { page: 'attendance', icon: 'fact_check', label: 'Attendance', count: () => openFlags().length },
    { page: 'users', icon: 'group', label: 'Users' },
    { page: 'clubs', icon: 'groups', label: 'Clubs' },
    { page: 'bookings', icon: 'confirmation_number', label: 'Bookings' },
    { page: 'ledger', icon: 'stars', label: 'Points ledger' },
  ] },
  { group: 'Audit', items: [{ page: 'changes', icon: 'history', label: 'Change log' }] },
];
const LABELS = Object.fromEntries(NAV.flatMap((g) => g.items.map((i) => [i.page, i.label])));

export function sidebar() {
  const groups = NAV.map((g) => `
    <nav class="nav-group" aria-label="${esc(g.group ?? 'Main')}">
      ${g.group ? `<div class="nav-label">${esc(g.group)}</div>` : ''}
      ${g.items.map((i) => {
        const n = i.count?.() ?? 0;
        return `<a class="nav-item${ui.page === i.page ? ' active' : ''}" href="#/${i.page}"${ui.page === i.page ? ' aria-current="page"' : ''}>
          ${icon(i.icon, 18)}<span class="label">${esc(i.label)}</span>${n ? `<span class="count-badge">${n}</span>` : ''}</a>`;
      }).join('')}
    </nav>`).join('');
  return `
    <div class="brand">
      <div class="brand-logos">
        <img class="unm" src="/assets/unm-logo.svg" alt="University of Nottingham" width="96" height="35" />
        <div class="divider"></div>
        <img class="scpd" src="/assets/scpd-logo.png" alt="s-CPD" width="112" height="41" />
      </div>
      <div class="eyebrow">Backend console</div>
    </div>
    ${groups}
    <div class="spacer"></div>
    <div class="account">
      <div class="avatar">${esc(initials(session.name))}</div>
      <div class="account-copy"><span class="name">${esc(session.name)}</span><span class="role">Admin</span></div>
      <button data-act="sign-out" title="Sign out" aria-label="Sign out">${icon('logout', 18)}</button>
    </div>`;
}

export function topbar() {
  const crumbs = ui.page === 'overview'
    ? '<span class="here">Overview</span>'
    : `<span class="eyebrow">${ui.page === 'changes' ? 'Audit' : 'Database'}</span><span class="slash">/</span><span class="here">${esc(LABELS[ui.page])}</span>`;
  const synced = !store.online
    ? `<span class="badge red">${icon('cloud_off', 12)}Offline</span>`
    : store.syncedAt
      ? `<span class="badge teal">${icon('cloud_done', 12)}Synced ${fmtTime(store.syncedAt.getTime())}</span>`
      : `<span class="badge grey">${icon('cloud_sync', 12)}Connecting</span>`;
  const listOpen = Boolean(ui.searchOpen && ui.search.trim());
  return `
    <div class="crumbs">${crumbs}</div>
    <div class="tools">
      <div class="global-search">
        <label class="search-box">${icon('search')}
          <input id="gsearch" type="search" autocomplete="off" placeholder="Search any record, ID or reference" value="${esc(ui.search)}" aria-label="Search any record" role="combobox" aria-expanded="${listOpen}" aria-controls="gsearch-list" aria-autocomplete="list" />
          <span class="kbd">/</span>
        </label>
        ${listOpen ? searchResults() : ''}
      </div>
      ${usingEmulators ? '<span class="badge grey">Emulators</span>' : ''}
      ${synced}
      <button class="round-btn" data-act="help" title="Help" aria-label="Help">${icon('help', 18)}</button>
    </div>`;
}

function searchResults() {
  const q = ui.search.trim().toLowerCase();
  const hits = [];
  const add = (page, id, title, meta, text) => { if (hits.length < 8 && text.toLowerCase().includes(q)) hits.push({ page, id, title, meta }); };
  for (const e of store.events.values()) if (e.reviewStatus !== 'Draft') add('events', e.id, e.title, `Event · ${e.id} · ${e.clubName}`, `${e.id} ${e.title} ${e.clubName}`);
  for (const u of store.users.values()) add('users', u.id, u.displayName, `User · ${u.studentId ?? 'staff'} · ${u.email ?? ''}`, `${u.id} ${u.displayName} ${u.email} ${u.studentId}`);
  for (const c of store.clubs.values()) add('clubs', c.id, c.name, `Club · ${c.id}`, `${c.id} ${c.name}`);
  for (const r of store.attendance.values()) add('attendance', r.id, userName(r.userId), `Attendance · ${r.id}`, r.id);
  for (const b of store.bookings.values()) add('bookings', b.id, b.name ?? userName(b.userId), `Booking · ${b.id}`, b.id);
  for (const l of store.ledger.values()) add('ledger', l.id, `${signed(l.points)} · ${userName(l.userId)}`, `Ledger · ${l.id}`, l.id);
  for (const a of store.audit) add('changes', a.id, `${a.label} · ${a.to ?? ''}`, `Change log · ${a.path}`, `${a.id} ${a.path}`);
  return `<div id="gsearch-list" class="search-results" role="listbox">${hits.length
    ? hits.map((h) => `<a role="option" href="#/${h.page}/${encodeURIComponent(h.id)}" data-act="close-search"><span class="t">${esc(h.title)}</span><span class="m">${esc(h.meta)}</span></a>`).join('')
    : '<div class="none">No record matches.</div>'}</div>`;
}

export function pageContent() {
  if (ui.page === 'overview') return overview();
  return tablePage(TABLES[ui.page]);
}

function pageHeader(eyebrow, title, desc, actions) {
  return `<div class="page-header">
    <div class="title-block"><span class="eyebrow">${esc(eyebrow)}</span><h1>${esc(title)}</h1><p class="desc">${esc(desc)}</p></div>
    <div class="header-actions">${actions}</div></div>`;
}
const exportBtn = (label = 'Export CSV') => `<button class="btn secondary" data-act="export">${icon('download')}${esc(label)}</button>`;

// ---- Shared derivations -----------------------------------------------------------------------

const pendingEvents = () => [...store.events.values()].filter((e) => e.reviewStatus === 'PendingReview')
  .sort((a, b) => ms(a.submittedAt) - ms(b.submittedAt));
const openFlags = () => [...store.attendance.values()].filter((r) => r.flagged && !r.rejectReason)
  .sort((a, b) => stageMs(b) - stageMs(a));
const stageMs = (r) => ms(r.arrival?.receivedAt ?? r.checkpoint?.receivedAt);
const eventOf = (id) => store.events.get(id);
const wasResubmitted = (eventId) => store.audit.some((a) => a.path === `events/${eventId}` && a.to === 'Changes requested');
const usersPoints = (uid) => [...store.ledger.values()].filter((l) => l.userId === uid).reduce((s, l) => s + (l.points ?? 0), 0);

function weekBounds(now = Date.now()) {
  const k = dayKey(now);
  const midnight = Date.parse(`${k}T00:00:00+08:00`);
  const weekday = (new Date(midnight + 8 * 3600_000).getUTCDay() + 6) % 7;
  const start = midnight - weekday * DAY;
  return [start, start + 7 * DAY];
}
function monthBounds(now = Date.now()) {
  const [y, m] = dayKey(now).split('-').map(Number);
  const start = Date.parse(`${y}-${String(m).padStart(2, '0')}-01T00:00:00+08:00`);
  const next = m === 12 ? `${y + 1}-01` : `${y}-${String(m + 1).padStart(2, '0')}`;
  return [start, Date.parse(`${next}-01T00:00:00+08:00`)];
}

function eventMeta(e) {
  switch (e.reviewStatus) {
    case 'PendingReview': return wasResubmitted(e.id) ? `resubmitted ${fmtWhen(ms(e.submittedAt))}` : 'first submission';
    case 'ChangesRequested': return 'feedback sent';
    case 'Approved': return e.state === 'Cancelled' ? 'cancelled by the club' : 'details locked';
    case 'Rejected': return 'closed';
    default: return 'draft';
  }
}
const eventStatusBadge = (e) => badge(statusLabel(e.reviewStatus));

function stagesCopy(r) {
  const e = eventOf(r.eventId);
  const rev = reversalOf(r.eventId, r.userId);
  const total = e?.attendanceMode === 'ArrivalAndCheckpoint' ? 2 : 1;
  const done = (r.arrival ? 1 : 0) + (r.checkpoint ? 1 : 0);
  const meta = r.rejectReason ? `Invalidated: ${r.rejectReason}`
    : rev ? `Points revoked: ${rev.reason ?? 'revoked in ledger'}`
      : r.flagged ? r.flagged
        : r.arrival && r.checkpoint ? 'Arrival, checkpoint' : r.arrival ? 'Arrival only' : r.checkpoint ? 'Checkpoint only' : '-';
  return { title: `${done} of ${total} stage${total > 1 ? 's' : ''}`, meta };
}
function methodOf(r) {
  const s = r.arrival ?? r.checkpoint;
  if (!s) return '-';
  return `${s.method === 'code' ? 'Backup code' : 'QR'}${s.offline ? ', offline' : ''}`;
}
function attendancePoints(r) {
  const rev = reversalOf(r.eventId, r.userId);
  if (rev) return rev.points;
  return awardOf(r.eventId, r.userId)?.points ?? 0;
}

const bookingStatus = (b) => effectiveBookingStatus(b, eventOf(b.eventId), store.attendance.get(`${b.eventId}_${b.userId}`));
function bookingStatusLabel(s) { return { booked: 'Booked', cancelled: 'Cancelled', no_show: 'No-show', waitlisted: 'Waitlisted' }[s] ?? s; }
function bookingOutcome(b) {
  const s = bookingStatus(b);
  if (s === 'cancelled') return { text: eventOf(b.eventId)?.state === 'Cancelled' ? 'Event cancelled' : 'Cancelled' };
  if (s === 'waitlisted') return { text: 'On the waitlist' };
  const rec = store.attendance.get(`${b.eventId}_${b.userId}`);
  if (rec) return { badge: attendanceStatus(rec), id: rec.id };
  const e = eventOf(b.eventId);
  if (e?.state === 'Cancelled') return { text: 'Event cancelled' };
  if (e && ms(e.start) > Date.now()) return { text: 'Event not started' };
  return { text: 'No scan received' };
}

const clubMembers = (clubId) => [...(store.members.get(clubId)?.entries() ?? [])].map(([uid, m]) => ({ uid, ...m }));
const clubEvents = (clubId) => [...store.events.values()].filter((e) => e.clubId === clubId && e.reviewStatus !== 'Draft');

/** Only the newest change to a club seat can be undone, and only once. */
export const canUndo = (entry) => canUndoEntry(entry, store.audit);

// ---- B1 Overview ------------------------------------------------------------------------------

function overview() {
  const now = Date.now();
  const pending = pendingEvents();
  const flags = openFlags();
  const oldest = oldestWaitDays(pending, now);
  const [wStart, wEnd] = weekBounds(now);
  const thisWeek = eventsThisWeek([...store.events.values()], wStart, wEnd);
  const [mStart, mEnd] = monthBounds(now);
  const monthEntries = [...store.ledger.values()].filter((l) => ms(l.createdAt) >= mStart && ms(l.createdAt) < mEnd);
  const awarded = monthEntries.filter((l) => l.points > 0).reduce((s, l) => s + l.points, 0);
  const revoked = monthEntries.filter((l) => l.points < 0).reduce((s, l) => s - l.points, 0);
  const month = new Intl.DateTimeFormat('en-GB', { timeZone: 'Asia/Kuala_Lumpur', month: 'short' }).format(now);
  const submittedEvents = [...store.events.values()].filter((e) => e.reviewStatus !== 'Draft');

  const stat = (label, value, foot, todo) => `<div class="card stat">
    <div class="stat-top"><span class="l">${esc(label)}</span>${todo ? badge('To do', 'gold', null) : ''}</div>
    <span class="v">${esc(value)}</span><span class="f">${esc(foot)}</span></div>`;

  const decisions = [
    ...pending.map((e) => ({
      title: e.title, go: `#/events/${encodeURIComponent(e.id)}`, badge: badge('Pending review'),
      meta: `${e.clubName} · ${fmtDay(ms(e.start))} · ${wasResubmitted(e.id) ? `resubmitted ${fmtDate(ms(e.submittedAt))}` : e.pointsRequested ? `${POINTS_PER_EVENT} pts requested` : 'no points requested'}`,
    })),
    ...flags.map((r) => ({
      title: `${userName(r.userId)} · ${eventOf(r.eventId)?.title ?? r.eventId}`, go: `#/attendance/${encodeURIComponent(r.id)}`, badge: badge('Under review'), meta: r.flagged,
    })),
  ];
  const rows = decisions.map((d, i) => `${i ? '<div class="hairline soft"></div>' : ''}
    <div class="decision"><span class="dot"></span>
      <div class="copy"><span class="t">${esc(d.title)}</span><span class="m">${esc(d.meta)}</span></div>
      ${d.badge}<a class="btn sm primary" href="${esc(d.go)}">Review</a></div>`).join('');

  const collections = [
    ['events', 'event', 'Events', submittedEvents.length], ['attendance', 'fact_check', 'Attendance', store.attendance.size],
    ['users', 'group', 'Users', store.users.size], ['clubs', 'groups', 'Clubs', store.clubs.size],
    ['bookings', 'confirmation_number', 'Bookings', store.bookings.size], ['ledger', 'stars', 'Points ledger', store.ledger.size],
  ].map(([page, ic, label, n]) => `<a class="coll-row" href="#/${page}">${icon(ic)}<span class="n">${label}</span><span class="c">${fmtNum(n)}</span>${icon('chevron_right')}</a>`).join('');

  const recent = store.audit.slice(0, 3).map((a) => `<div class="change-item">
      <div class="holder"><span class="dot ${a.to === 'Rejected' || a.area === 'points' ? 'red' : 'teal'}"></span></div>
      <div class="copy"><span class="t">${esc(a.label)} · ${esc(changeVerb(a))}</span>
      <span class="m">${esc(changeLine(a))} · ${esc(fmtWhen(ms(a.at)).replace(/^T/, 't').replace(/^Y/, 'y'))}</span></div></div>`).join('');

  return `
    ${pageHeader(`s-CPD office · ${fmtDay(now)}`, 'Overview', 'What needs a decision today, and the state of each collection.', exportBtn('Export report'))}
    <div class="stat-row">
      ${stat('Pending review', pending.length, oldest === null ? (pending.length ? 'Waiting for review' : 'Nothing waiting') : `Oldest has waited ${oldest} day${oldest === 1 ? '' : 's'}`, pending.length > 0)}
      ${stat('Flagged attendance', flags.length, flags.length ? 'Points are held until you decide' : 'No flagged records', flags.length > 0)}
      ${stat('Events this week', thisWeek.length, `${thisWeek.filter((e) => e.reviewStatus === 'Approved').length} approved · ${thisWeek.filter((e) => e.reviewStatus === 'PendingReview').length} pending`)}
      ${stat(`Points awarded, ${month}`, fmtNum(awarded), `${fmtNum(revoked)} pts revoked after review`)}
    </div>
    <div class="overview-cols">
      <section class="card decisions">
        <div class="card-head"><div class="card-title"><span class="eyebrow">Queue</span><h2 class="t">Needs a decision</h2></div>
          ${badge(`${decisions.length} open`, decisions.length ? 'gold' : 'teal', null)}</div>
        <div class="hairline"></div>
        ${rows || '<p class="empty">Nothing to decide. New submissions and flagged check-ins appear here.</p>'}
      </section>
      <div class="side-col">
        <section class="card collections">
          <div class="card-head"><div class="card-title"><span class="eyebrow">Database</span><h2 class="t sm">Collections</h2></div></div>
          <div class="hairline"></div>${collections}
        </section>
        <section class="card changes">
          <div class="card-head end"><div class="card-title"><span class="eyebrow">Audit</span><h2 class="t sm">Recent changes</h2></div>
            <a class="text-link" href="#/changes">Change log${icon('chevron_right')}</a></div>
          <div class="hairline"></div>
          ${recent || '<p class="small-text">No changes yet. Every decision made here is logged.</p>'}
        </section>
      </div>
    </div>`;
}

function changeVerb(a) {
  if (a.undoes) return 'change undone';
  return { events: `event ${String(a.to).toLowerCase()}`, attendance: `attendance ${String(a.to).toLowerCase()}`, users: 'role changed', points: 'points revoked', clubs: 'club added' }[a.area] ?? 'changed';
}
function changeLine(a) { return a.from ? `${a.from} → ${a.to}` : (a.to ?? ''); }

export function exportOverview() {
  const rows = [
    ['Pending review', pendingEvents().length], ['Flagged attendance', openFlags().length],
    ['Events', [...store.events.values()].filter((e) => e.reviewStatus !== 'Draft').length],
    ['Attendance records', store.attendance.size], ['Users', store.users.size],
    ['Clubs', store.clubs.size], ['Bookings', store.bookings.size], ['Ledger entries', store.ledger.size],
    ...pendingEvents().map((e) => [`Pending: ${e.title}`, e.id]), ...openFlags().map((r) => [`Flagged: ${userName(r.userId)}`, r.id]),
  ];
  downloadCsv(`scpd-overview-${dayKey(Date.now())}.csv`, ['Item', 'Value'], rows);
}

// ---- Table pages (B2, B4, B6-B10) ---------------------------------------------------------------

const copy = (t, m) => `<div class="copy"><span class="t">${esc(t)}</span><span class="m">${esc(m)}</span></div>`;
const text = (s) => `<span class="cell-text">${esc(s)}</span>`;
const num = (s) => `<span class="cell-num">${esc(s)}</span>`;
const go = (page, id, label, primary) => `<a class="btn sm ${primary ? 'primary' : 'secondary'}" href="#/${page}/${encodeURIComponent(id)}">${label}</a>`;
const byText = (f) => (a, b) => String(f(a) ?? '').localeCompare(String(f(b) ?? ''), 'en-GB', { sensitivity: 'base' });
const byNum = (f) => (a, b) => f(a) - f(b);

const TABLES = {
  events: {
    key: 'events', eyebrow: (n) => `Collection · ${fmtNum(n)} records`, title: 'Events',
    desc: 'Review club submissions before they reach students.', search: 'Search title, club or reference',
    rows: () => [...store.events.values()].filter((e) => e.reviewStatus !== 'Draft'),
    toggles: [['all', 'All'], ['PendingReview', 'Pending review'], ['ChangesRequested', 'Changes requested'], ['Approved', 'Approved'], ['Rejected', 'Rejected']]
      .map(([id, label]) => ({ id, label, test: (e) => id === 'all' || e.reviewStatus === id })),
    sorts: [
      { id: 'review', label: 'needs review first', cmp: (a, b) => rank(a) - rank(b) || ms(b.start) - ms(a.start) },
      { id: 'title', label: 'title A-Z', cmp: byText((e) => e.title) },
      { id: 'start', label: 'date, latest first', cmp: (a, b) => ms(b.start) - ms(a.start) },
    ],
    columns: [
      { label: 'Event', flex: true, sort: 'title', cell: (e) => copy(e.title, `${e.id} · ${eventMeta(e)}`) },
      { label: 'Club', w: 200, cell: (e) => text(e.clubName) },
      { label: 'Schedule', w: 180, sort: 'start', cell: (e) => copy(fmtDay(ms(e.start)), `${fmtTime(ms(e.start))}-${fmtTime(ms(e.end))} · ${e.venue}`) },
      { label: 'Places', w: 60, end: true, cell: (e) => num(e.capacity) },
      { label: 'Points', w: 60, end: true, cell: (e) => num(e.pointsRequested && e.reviewStatus !== 'Rejected' ? POINTS_PER_EVENT : '-') },
      { label: 'Review status', w: 180, cell: eventStatusBadge },
      { label: '', w: 80, end: true, cell: (e) => go('events', e.id, e.reviewStatus === 'PendingReview' ? 'Review' : 'View', e.reviewStatus === 'PendingReview') },
    ],
    text: (e) => `${e.id} ${e.title} ${e.clubName} ${e.venue}`, date: (e) => ms(e.start), club: (e) => e.clubId,
    csv: [['ID', (e) => e.id], ['Title', (e) => e.title], ['Club', (e) => e.clubName], ['Start', (e) => `${fmtDay(ms(e.start))} ${fmtTime(ms(e.start))}`],
      ['Venue', (e) => e.venue], ['Places', (e) => e.capacity], ['Booked', (e) => e.bookedCount], ['Status', (e) => statusLabel(e.reviewStatus)], ['Feedback', (e) => e.reviewComment]],
  },
  attendance: {
    key: 'attendance', eyebrow: (n) => `Collection · ${fmtNum(n)} records`, title: 'Attendance',
    desc: 'Check flagged scans and correct records. Every correction is logged.', search: 'Search student, ID or event', select: true,
    rowLabel: (r) => `${userName(r.userId)} (${eventOf(r.eventId)?.title ?? r.eventId})`,
    rows: () => [...store.attendance.values()],
    toggles: [['all', 'All'], ['Under review', 'Under review'], ['Verified', 'Verified'], ['Incomplete', 'Incomplete'], ['Rejected', 'Rejected']]
      .map(([id, label]) => ({ id, label, test: (r) => id === 'all' || attendanceStatus(r) === id })),
    sorts: [
      { id: 'review', label: 'needs review first', cmp: (a, b) => arank(a) - arank(b) || stageMs(b) - stageMs(a) },
      { id: 'name', label: 'student A-Z', cmp: byText((r) => userName(r.userId)) },
      { id: 'newest', label: 'newest first', cmp: (a, b) => stageMs(b) - stageMs(a) },
    ],
    columns: [
      { label: 'Student', flex: true, sort: 'name', cell: (r) => copy(userName(r.userId), store.users.get(r.userId)?.studentId ?? r.userId) },
      { label: 'Event', w: 170, cell: (r) => copy(eventOf(r.eventId)?.title ?? r.eventId, fmtDay(ms(eventOf(r.eventId)?.start))) },
      { label: 'Stages', w: 230, cell: (r) => { const s = stagesCopy(r); return copy(s.title, s.meta); } },
      { label: 'Method', w: 100, cell: (r) => text(methodOf(r)) },
      { label: 'Status', w: 140, cell: (r) => badge(attendanceStatus(r)) },
      { label: 'Points', w: 50, end: true, cell: (r) => num(signed(attendancePoints(r)).replace('+', '')) },
      { label: '', w: 80, end: true, cell: (r) => go('attendance', r.id, attendanceStatus(r) === 'Under review' ? 'Review' : 'View', attendanceStatus(r) === 'Under review') },
    ],
    text: (r) => `${r.id} ${userName(r.userId)} ${store.users.get(r.userId)?.studentId ?? ''} ${eventOf(r.eventId)?.title ?? ''}`,
    date: stageMs, club: (r) => r.clubId,
    csv: [['Record', (r) => r.id], ['Student', (r) => userName(r.userId)], ['Student ID', (r) => store.users.get(r.userId)?.studentId],
      ['Event', (r) => eventOf(r.eventId)?.title ?? r.eventId], ['Stages', (r) => stagesCopy(r).title], ['Method', methodOf],
      ['Status', attendanceStatus], ['Flag', (r) => r.flagged], ['Reject reason', (r) => r.rejectReason], ['Points', attendancePoints]],
  },
  users: {
    key: 'users', eyebrow: (n) => `Collection · ${fmtNum(n)} records`, title: 'Users',
    desc: 'Look up accounts and manage roles and club membership.', search: 'Search name, ID or email',
    rows: () => [...store.users.values()],
    toggles: ['Student', 'Committee', 'Admin'].reduce((list, role) => [...list, { id: role, label: role, test: (u) => accountRole(u.id) === role }],
      [{ id: 'all', label: 'All', test: () => true }]),
    sorts: [
      { id: 'name', label: 'name A-Z', cmp: byText((u) => u.displayName) },
      { id: 'points', label: 'points, most first', cmp: (a, b) => usersPoints(b.id) - usersPoints(a.id) },
    ],
    columns: [
      { label: 'User', flex: true, sort: 'name', cell: (u) => `<div class="avatar sm">${esc(initials(u.displayName))}</div>${copy(u.displayName, u.email ?? u.id)}`, gap: 10 },
      { label: 'ID', w: 80, cell: (u) => text(u.studentId ?? (store.admins.has(u.id) ? 'Staff' : '-')) },
      { label: 'Role', w: 110, cell: (u) => { const r = accountRole(u.id); return badge(r, r === 'Admin' ? 'navy' : r === 'Committee' ? 'teal' : 'grey', null); } },
      { label: 'Club', w: 200, cell: (u) => text(membershipsOf(u.id).map((m) => clubName(m.clubId)).join(', ') || '-') },
      { label: 'Points', w: 70, end: true, sort: 'points', cell: (u) => num(store.admins.has(u.id) ? '-' : usersPoints(u.id)) },
      { label: 'Phone bound', w: 140, cell: (u) => text(u.deviceBoundAt ? fmtWhen(ms(u.deviceBoundAt)) : 'No phone yet') },
      { label: '', w: 70, end: true, cell: (u) => go('users', u.id, 'Edit') },
    ],
    text: (u) => `${u.id} ${u.displayName} ${u.email} ${u.studentId}`, club: (u) => membershipsOf(u.id).map((m) => m.clubId),
    csv: [['UID', (u) => u.id], ['Name', (u) => u.displayName], ['Email', (u) => u.email], ['Student ID', (u) => u.studentId],
      ['Role', (u) => accountRole(u.id)], ['Clubs', (u) => membershipsOf(u.id).map((m) => `${clubName(m.clubId)} (${m.role})`).join('; ')], ['Points', (u) => usersPoints(u.id)]],
  },
  clubs: {
    key: 'clubs', eyebrow: (n) => `Collection · ${fmtNum(n)} records`, title: 'Clubs',
    desc: 'Clubs and societies, their committee accounts and their submissions.', search: 'Search club name or ID',
    extraAction: `<button class="btn primary" data-act="add-club">${icon('add')}Add club</button>`,
    rows: () => [...store.clubs.values()],
    toggles: [
      { id: 'all', label: 'All', test: () => true },
      { id: 'open', label: 'Open submissions', test: (c) => clubEvents(c.id).some((e) => ['PendingReview', 'ChangesRequested'].includes(e.reviewStatus)) },
      { id: 'none', label: 'No committee account', test: (c) => clubMembers(c.id).length === 0 },
    ],
    sorts: [
      { id: 'name', label: 'name A-Z', cmp: byText((c) => c.name) },
      { id: 'events', label: 'events, most first', cmp: (a, b) => clubEvents(b.id).length - clubEvents(a.id).length },
    ],
    columns: [
      { label: 'Club', flex: true, sort: 'name', cell: (c) => copy(c.name, `clubs / ${c.id}`) },
      { label: 'Committee accounts', w: 200, cell: (c) => {
        const m = clubMembers(c.id);
        if (!m.length) return badge('No committee account', 'gold', 'person_off');
        const names = m.map((x) => userName(x.uid));
        return copy(`${m.length} account${m.length > 1 ? 's' : ''}`, `${names.slice(0, 2).join(', ')}${names.length > 2 ? ` +${names.length - 2}` : ''}`);
      } },
      { label: 'Events', w: 70, end: true, sort: 'events', cell: (c) => num(clubEvents(c.id).length) },
      { label: 'Open submissions', w: 170, cell: (c) => {
        const ev = clubEvents(c.id);
        const p = ev.filter((e) => e.reviewStatus === 'PendingReview').length;
        if (p) return badge(`${p} pending`, 'gold', 'schedule');
        return ev.some((e) => e.reviewStatus === 'ChangesRequested') ? badge('Changes requested') : text('-');
      } },
      { label: 'Attendances', w: 100, end: true, cell: (c) => num([...store.attendance.values()].filter((r) => r.clubId === c.id).length) },
      { label: 'Latest event', w: 170, cell: (c) => {
        const e = clubEvents(c.id).filter((x) => x.reviewStatus === 'Approved').sort((a, b) => ms(b.start) - ms(a.start))[0];
        return e ? copy(e.title, fmtDay(ms(e.start))) : text('-');
      } },
      { label: '', w: 70, end: true, cell: (c) => go('clubs', c.id, 'View') },
    ],
    text: (c) => `${c.id} ${c.name}`,
    csv: [['ID', (c) => c.id], ['Name', (c) => c.name], ['Contact', (c) => c.contact], ['Committee accounts', (c) => clubMembers(c.id).length], ['Events', (c) => clubEvents(c.id).length]],
  },
  bookings: {
    key: 'bookings', eyebrow: (n) => `Collection · ${fmtNum(n)} records`, title: 'Bookings',
    desc: 'Every place a student has booked, with the attendance outcome it led to.', search: 'Search reference, student or event',
    rows: () => [...store.bookings.values()],
    toggles: [['all', 'All'], ['booked', 'Booked'], ['waitlisted', 'Waitlisted'], ['cancelled', 'Cancelled'], ['no_show', 'No-show']]
      .map(([id, label]) => ({ id, label, test: (b) => id === 'all' || bookingStatus(b) === id })),
    sorts: [
      { id: 'newest', label: 'newest first', cmp: (a, b) => ms(b.createdAt) - ms(a.createdAt) },
      { id: 'ref', label: 'reference A-Z', cmp: byText((b) => b.id) },
    ],
    columns: [
      { label: 'Booking', w: 150, sort: 'ref', cell: (b) => copy(b.id, fmtWhen(ms(b.createdAt))) },
      { label: 'Student', flex: true, cell: (b) => copy(b.name ?? userName(b.userId), b.studentId ?? '-') },
      { label: 'Event', w: 190, cell: (b) => copy(eventOf(b.eventId)?.title ?? b.eventId, fmtDay(ms(eventOf(b.eventId)?.start))) },
      { label: 'Booking status', w: 140, cell: (b) => badge(bookingStatusLabel(bookingStatus(b))) },
      { label: 'Attendance outcome', w: 200, cell: (b) => { const o = bookingOutcome(b); return o.badge ? badge(o.badge) : text(o.text); } },
      { label: '', w: 70, end: true, cell: (b) => go('bookings', b.id, 'View') },
    ],
    text: (b) => `${b.id} ${b.name} ${b.studentId} ${eventOf(b.eventId)?.title ?? ''}`, date: (b) => ms(b.createdAt), club: (b) => b.clubId,
    csv: [['Reference', (b) => b.id], ['Student', (b) => b.name], ['Student ID', (b) => b.studentId], ['Event', (b) => eventOf(b.eventId)?.title ?? b.eventId],
      ['Status', (b) => bookingStatusLabel(bookingStatus(b))], ['Outcome', (b) => { const o = bookingOutcome(b); return o.badge ?? o.text; }]],
  },
  ledger: {
    key: 'ledger', eyebrow: (n) => `Collection · ${fmtNum(n)} entries`, title: 'Points ledger',
    desc: 'One entry per award or reversal. Entries are never edited: a reversal adds a new entry.', search: 'Search entry, student or event',
    rows: () => [...store.ledger.values()],
    toggles: [
      { id: 'all', label: 'All', test: () => true },
      { id: 'credited', label: 'Credited', test: (l) => l.points > 0 },
      { id: 'revoked', label: 'Revoked', test: (l) => l.points < 0 },
    ],
    sorts: [
      { id: 'newest', label: 'newest first', cmp: (a, b) => ms(b.createdAt) - ms(a.createdAt) },
      { id: 'ref', label: 'entry A-Z', cmp: byText((l) => l.id) },
    ],
    columns: [
      { label: 'Entry', w: 170, sort: 'ref', cell: (l) => copy(l.id, `${fmtDate(ms(l.createdAt))}, ${fmtTime(ms(l.createdAt))}`) },
      { label: 'Student', w: 164, cell: (l) => copy(userName(l.userId), store.users.get(l.userId)?.studentId ?? l.userId) },
      { label: 'Event', flex: true, cell: (l) => copy(l.eventTitle ?? l.eventId, eventOf(l.eventId) ? fmtDay(ms(eventOf(l.eventId).start)) : l.eventDate ?? '') },
      { label: 'Points', w: 60, end: true, cell: (l) => num(signed(l.points)) },
      { label: 'Type', w: 120, cell: (l) => badge(l.points < 0 ? 'Revoked' : 'Credited') },
      { label: 'Reason', w: 240, cell: (l) => copy(l.points < 0 ? (l.reason ?? 'Reversal') : (l.reason ?? 'Award'),
        l.points < 0 ? `reverses ${l.eventId}_${l.userId}_award` : `attendance / ${l.eventId}_${l.userId}${reversalOf(l.eventId, l.userId) ? ' · later revoked' : ''}`) },
      { label: '', w: 70, end: true, cell: (l) => go('ledger', l.id, 'View') },
    ],
    text: (l) => `${l.id} ${userName(l.userId)} ${l.eventTitle} ${l.reason}`, date: (l) => ms(l.createdAt),
    csv: [['Entry', (l) => l.id], ['Student', (l) => userName(l.userId)], ['Event', (l) => l.eventTitle], ['Event date', (l) => l.eventDate],
      ['Points', (l) => l.points], ['Reason', (l) => l.reason], ['Created', (l) => `${fmtDate(ms(l.createdAt))} ${fmtTime(ms(l.createdAt))}`]],
  },
  changes: {
    key: 'changes', eyebrow: (n) => `Audit · ${fmtNum(n)} entries`, title: 'Change log',
    desc: 'Every correction and review decision, with who made it and why. Entries cannot be edited or deleted.', search: 'Search record, admin or reason',
    rows: () => store.audit,
    toggles: [['all', 'All'], ['events', 'Events'], ['attendance', 'Attendance'], ['users', 'Users'], ['points', 'Points'], ['clubs', 'Clubs']]
      .map(([id, label]) => ({ id, label, test: (a) => id === 'all' || a.area === id, hideEmpty: id === 'clubs' })),
    sorts: [{ id: 'newest', label: 'newest first', cmp: (a, b) => ms(b.at) - ms(a.at) }, { id: 'oldest', label: 'oldest first', cmp: (a, b) => ms(a.at) - ms(b.at) }],
    columns: [
      { label: 'When', w: 170, sort: 'newest', cell: (a) => copy(fmtDate(ms(a.at)), `${fmtTime(ms(a.at))} · ${a.byName ?? a.by}`) },
      { label: 'Record', w: 200, cell: (a) => copy(a.label, a.path.replace('/', ' / ')) },
      { label: 'Change', w: 306, cell: (a) => copy(changeLine(a), a.detail ?? '') },
      { label: 'Reason', flex: true, cell: (a) => `<span class="reason">${esc(a.reason || '-')}</span>` },
      { label: '', w: 90, end: true, cell: (a) => (canUndo(a)
        ? `<button class="btn sm secondary" data-act="undo" data-id="${esc(a.id)}">${icon('undo')}Undo</button>`
        : go('changes', a.id, 'View')) },
    ],
    text: (a) => `${a.id} ${a.label} ${a.path} ${a.byName} ${a.reason} ${a.detail}`, date: (a) => ms(a.at),
    csv: [['When', (a) => `${fmtDate(ms(a.at))} ${fmtTime(ms(a.at))}`], ['By', (a) => a.byName], ['Record', (a) => a.path], ['Label', (a) => a.label],
      ['From', (a) => a.from], ['To', (a) => a.to], ['Detail', (a) => a.detail], ['Reason', (a) => a.reason]],
  },
};
const rank = (e) => ({ PendingReview: 0, ChangesRequested: 1, Approved: 2, Rejected: 3 }[e.reviewStatus] ?? 4);
const arank = (r) => ({ 'Under review': 0, Incomplete: 1, Rejected: 2, Verified: 3 }[attendanceStatus(r)] ?? 4);

/** Rows after the toggle, search box and filters, sorted: what the table and Export CSV show. */
export function visibleRows(cfg) {
  const st = tableState(cfg.key);
  const toggle = cfg.toggles.find((x) => x.id === st.toggle) ?? cfg.toggles[0];
  const q = st.q.trim().toLowerCase();
  const sort = cfg.sorts.find((s) => s.id === st.sort) ?? cfg.sorts[0];
  const [wS, wE] = weekBounds();
  const [mS, mE] = monthBounds();
  const inRange = (t) => ({ any: true, week: t >= wS && t < wE, month: t >= mS && t < mE, past30: t >= Date.now() - 30 * DAY && t <= Date.now() }[st.range]);
  return cfg.rows()
    .filter(toggle.test)
    .filter((r) => !q || cfg.text(r).toLowerCase().includes(q))
    .filter((r) => !st.club || !cfg.club || [cfg.club(r)].flat().includes(st.club))
    .filter((r) => st.range === 'any' || !cfg.date || inRange(cfg.date(r)))
    .sort((a, b) => sort.cmp(a, b) * st.dir);
}

export function exportTable(key) {
  const cfg = TABLES[key];
  const st = tableState(key);
  let rows = visibleRows(cfg);
  if (cfg.select && st.selected.size) rows = rows.filter((r) => st.selected.has(r.id));
  downloadCsv(`scpd-${key}-${dayKey(Date.now())}.csv`, cfg.csv.map(([h]) => h), rows.map((r) => cfg.csv.map(([, f]) => f(r))));
}
export const tableConfig = (key) => TABLES[key];

function pager(page, pages) {
  const want = new Set([1, 2, 3, page, pages].filter((p) => p >= 1 && p <= pages));
  const list = [...want].sort((a, b) => a - b);
  let out = `<button class="page" data-act="page" data-page="${page - 1}" ${page <= 1 ? 'disabled' : ''} aria-label="Previous page">${icon('chevron_left')}</button>`;
  list.forEach((p, i) => {
    if (i && p - list[i - 1] > 1) out += '<span>…</span>';
    out += `<button class="page${p === page ? ' on' : ''}" data-act="page" data-page="${p}"${p === page ? ' aria-current="page"' : ''}>${p}</button>`;
  });
  return `${out}<button class="page" data-act="page" data-page="${page + 1}" ${page >= pages ? 'disabled' : ''} aria-label="Next page">${icon('chevron_right')}</button>`;
}

function tablePage(cfg) {
  const st = tableState(cfg.key);
  const all = cfg.rows();
  const rows = visibleRows(cfg);
  const pages = Math.max(1, Math.ceil(rows.length / PAGE_SIZE));
  st.page = Math.min(Math.max(1, st.page), pages);
  const shown = rows.slice((st.page - 1) * PAGE_SIZE, st.page * PAGE_SIZE);
  const sort = cfg.sorts.find((s) => s.id === st.sort) ?? cfg.sorts[0];
  const highlight = ui.id ?? ui.dialog?.id;

  const toggles = cfg.toggles.map((tg) => {
    const n = all.filter(tg.test).length;
    if (tg.hideEmpty && !n) return '';
    return `<button class="toggle${st.toggle === tg.id ? ' on' : ''}" data-act="toggle" data-id="${tg.id}" aria-pressed="${st.toggle === tg.id}">
      <span class="l">${esc(tg.label)}</span><span class="n">${fmtNum(n)}</span></button>`;
  }).join('');

  const cellStyle = (c) => (c.flex ? '' : `width:${c.w}px;`) + (c.gap ? `gap:${c.gap}px;` : '');
  const selectCell = (r) => (cfg.select
    ? `<div class="cell" role="cell" style="width:20px"><button class="check" data-act="select" data-id="${esc(r.id)}" aria-label="Select ${esc(cfg.rowLabel ? cfg.rowLabel(r) : r.id)}" aria-pressed="${st.selected.has(r.id)}">${icon(st.selected.has(r.id) ? 'check_box' : 'check_box_outline_blank', 18)}</button></div>` : '');
  const allOnPage = shown.length > 0 && shown.every((r) => st.selected.has(r.id));
  const sortState = (c) => (!c.sort ? '' : sort.id !== c.sort ? ' aria-sort="none"' : ` aria-sort="${st.dir < 0 ? 'descending' : 'ascending'}"`);
  const head = `<div role="rowgroup"><div class="trow head" role="row">
    ${cfg.select ? `<div class="cell" role="columnheader" style="width:20px"><button class="check" data-act="select-page" aria-label="Select this page" aria-pressed="${allOnPage}">${icon(allOnPage ? 'check_box' : 'check_box_outline_blank', 18)}</button></div>` : ''}
    ${cfg.columns.map((c) => `<div class="cell${c.flex ? ' flex' : ''}${c.end ? ' end' : ''}" style="${c.flex ? '' : `width:${c.w}px`}" role="columnheader"${sortState(c)}>
      ${c.sort ? `<button class="hcell" data-act="sort" data-id="${c.sort}">${esc(c.label)}${icon('unfold_more', 14)}</button>` : `<span class="hcell">${esc(c.label)}</span>`}</div>`).join('')}
  </div></div>`;
  const body = `<div role="rowgroup">${shown.map((r) => `<div class="trow${r.id === highlight ? ' sel' : ''}" role="row">${selectCell(r)}
    ${cfg.columns.map((c) => `<div class="cell${c.flex ? ' flex' : ''}${c.end ? ' end' : ''}" role="cell" style="${cellStyle(c)}">${c.cell(r)}</div>`).join('')}</div>`).join('')
    || `<div class="table-empty">${all.length ? 'No records match these filters.' : 'No records yet.'}</div>`}</div>`;

  const clubOptions = [...store.clubs.values()].sort(byText((c) => c.name))
    .map((c) => `<option value="${esc(c.id)}"${st.club === c.id ? ' selected' : ''}>${esc(c.name)}</option>`).join('');
  const activeFilters = (st.club ? 1 : 0) + (st.range !== 'any' ? 1 : 0);
  const filters = st.filtersOpen ? `<div class="filters-pop">
    ${cfg.club ? `<label>Club<select class="select" data-act="filter-club"><option value="">Any club</option>${clubOptions}</select></label>` : ''}
    ${cfg.date ? `<label>Date<select class="select" data-act="filter-range">
      ${[['any', 'Any time'], ['week', 'This week'], ['month', 'This month'], ['past30', 'Last 30 days']].map(([v, l]) => `<option value="${v}"${st.range === v ? ' selected' : ''}>${l}</option>`).join('')}
      </select></label>` : ''}
    ${!cfg.club && !cfg.date ? '<p class="small-text">Use the buttons above the table to filter this collection.</p>' : ''}
    <button class="btn sm secondary" data-act="filters-clear">Clear filters</button></div>` : '';

  const first = rows.length ? (st.page - 1) * PAGE_SIZE + 1 : 0;
  const selectedNote = cfg.select && st.selected.size ? ` · ${st.selected.size} selected for export` : '';
  return `
    ${pageHeader(cfg.eyebrow(all.length), cfg.title, cfg.desc, `${exportBtn()}${cfg.extraAction ?? ''}`)}
    <div class="toggles" role="group" aria-label="Filter by status">${toggles}</div>
    <section class="card table-card">
      <div class="toolbar">
        <div class="toolbar-left">
          <label class="search-box table-search">${icon('search')}
            <input id="q-${cfg.key}" type="search" autocomplete="off" placeholder="${esc(cfg.search)}" value="${esc(st.q)}" aria-label="${esc(cfg.search)}" /></label>
          <div class="filters-wrap">
            <button class="btn secondary" data-act="filters" aria-expanded="${st.filtersOpen}">${icon('filter_list')}Filters${activeFilters ? ` · ${activeFilters}` : ''}</button>
            ${filters}
          </div>
        </div>
        <button class="sort-btn" data-act="sort-cycle">Sorted by: ${esc(sort.label)}${st.dir < 0 ? ' (reversed)' : ''}${icon('swap_vert')}</button>
      </div>
      <div class="table-scroll"><div role="table" aria-label="${esc(cfg.title)}">${head}${body}</div></div>
      <div class="tfoot"><span>Showing ${first}-${first ? first + shown.length - 1 : 0} of ${fmtNum(rows.length)}${selectedNote}</span>
        <div class="pager">${pager(st.page, pages)}</div></div>
    </section>`;
}

// ---- Drawers (B3 and the record views) --------------------------------------------------------

const rf = (k, v) => `<div class="rfield"><span class="k">${esc(k)}</span><span class="v">${esc(v ?? '-')}</span></div>`;
const pair = (a, b) => `<div class="field-pair">${a}${b ?? '<div class="rfield"></div>'}</div>`;

function drawer(eyebrow, title, body, foot = '') {
  return `<div class="scrim" data-act="close"></div>
    <aside class="drawer" role="dialog" aria-modal="true" aria-labelledby="drawer-heading">
      <div class="drawer-head"><div class="drawer-title"><span class="eyebrow">${esc(eyebrow)}</span><h2 id="drawer-heading" class="t" tabindex="-1">${esc(title)}</h2></div>
        <button class="round-btn sm" data-act="close" aria-label="Close">${icon('close', 18)}</button></div>
      <div class="drawer-body">${body}</div>
      ${foot ? `<div class="drawer-foot">${foot}</div>` : ''}
    </aside>`;
}
const missing = (what) => drawer('Not found', what, '<p class="body-text">This record does not exist any more, or it is still loading.</p>');

function eventDrawer(e) {
  if (!e) return missing('Event');
  const pending = e.reviewStatus === 'PendingReview';
  const by = store.users.get(e.createdBy);
  const files = [[e.posterFile, 'image'], [e.venueApprovalFile, 'description']].filter(([f]) => f);
  const attachments = files.length ? files.map(([f, ic]) => `<div class="attachment">${icon(ic, 18)}
    ${copy(f, /\.pdf$/i.test(f) ? 'PDF · file name only' : 'Image · file name only')}</div>`).join('')
    : '<p class="small-text">No files attached. Uploads need Cloud Storage, which the free plan does not include.</p>';
  const error = ui.form.reviewError;
  const body = `
    <div class="row-gap">${eventStatusBadge(e)}${pending ? badge(wasResubmitted(e.id) ? 'Resubmitted' : 'First submission', 'grey', null) : ''}${e.state === 'Cancelled' ? badge('Cancelled') : ''}</div>
    <p class="big-title">${esc(e.title)}</p>
    <p class="body-text">${esc(e.description)}</p>
    <div class="hairline"></div>
    ${pair(rf('Date', fmtDay(ms(e.start))), rf('Time', `${fmtTime(ms(e.start))}-${fmtTime(ms(e.end))}`))}
    ${pair(rf('Venue', e.venue), rf('Places', `${e.capacity}${e.reviewStatus === 'Approved' ? ` · ${e.bookedCount ?? 0} booked` : ''}`))}
    ${pair(rf('Points requested', e.pointsRequested ? `${POINTS_PER_EVENT} pts` : 'No points'), rf('Attendance check', e.attendanceMode === 'ArrivalAndCheckpoint' ? 'Arrival and checkpoint' : 'Arrival only'))}
    ${pair(rf('Tags', (e.tags ?? []).join(', ') || '-'), rf('Organiser contact', e.organiserContact))}
    ${e.pointsJustification ? rf('Why it earns points', e.pointsJustification) : ''}
    ${e.cancelReason ? rf('Cancel reason', e.cancelReason) : ''}
    <p class="small-text">Submitted by ${esc(by?.displayName ?? e.createdBy ?? 'the club')}${by?.email ? ` (${esc(by.email)})` : ''}${e.submittedAt ? ` on ${esc(fmtDate(ms(e.submittedAt)))}, ${esc(fmtTime(ms(e.submittedAt)))}` : ''}.</p>
    <div class="hairline"></div>
    <span class="eyebrow">Attachments</span>
    <div style="display:flex;flex-direction:column;gap:6px">${attachments}</div>
    ${pending ? `<div class="form-field"><label class="label" for="feedback">Feedback to the club</label>
      <textarea id="feedback" class="textarea" data-bind maxlength="1000" aria-describedby="feedback-help"${error ? ' aria-invalid="true"' : ''} placeholder="Explain what must change before resubmission">${val('feedback')}</textarea>
      <p id="feedback-help" class="helper${error ? ' error' : ''}"${error ? ' role="alert"' : ''}>${esc(error ?? 'Required to request changes or reject. Optional when approving.')}</p></div>`
      : e.reviewComment ? `<div class="form-field"><span class="label">Feedback sent to the club</span><p class="body-text">${esc(e.reviewComment)}</p></div>` : ''}`;
  const foot = pending ? `
    <div class="lock-hint">${icon('lock', 14)}Approving locks the event details and opens booking.</div>
    <button class="btn primary full" data-act="review" data-id="${esc(e.id)}" data-decision="Approved" ${ui.busy ? 'disabled' : ''}>${icon('check')}Approve and publish</button>
    <div class="row-8">
      <button class="btn secondary grow" data-act="review" data-id="${esc(e.id)}" data-decision="ChangesRequested" ${ui.busy ? 'disabled' : ''}>${icon('edit_note')}Request changes</button>
      <button class="btn danger-soft grow" data-act="review" data-id="${esc(e.id)}" data-decision="Rejected" ${ui.busy ? 'disabled' : ''}>${icon('block')}Reject</button>
    </div>` : '';
  return drawer(`${e.id} · ${e.clubName}`, pending ? 'Review submission' : 'Event', body, foot);
}

function stageLine(label, s) {
  if (!s) return rf(label, 'Not scanned');
  return rf(label, `${fmtDay(ms(s.receivedAt))}, ${fmtTime(ms(s.receivedAt))} · ${s.method === 'code' ? 'Backup code' : 'QR'}${s.offline ? ', saved offline' : ''}`);
}

function attendanceDrawer(r) {
  if (!r) return missing('Attendance record');
  const e = eventOf(r.eventId);
  const u = store.users.get(r.userId);
  const status = attendanceStatus(r);
  const award = awardOf(r.eventId, r.userId);
  const reversal = reversalOf(r.eventId, r.userId);
  const body = `
    <div class="row-gap">${badge(status)}</div>
    <p class="big-title">${esc(u?.displayName ?? r.userId)}</p>
    <p class="body-text">${esc(e?.title ?? r.eventId)} · ${esc(fmtDay(ms(e?.start)))}</p>
    <div class="hairline"></div>
    ${pair(rf('Student ID', u?.studentId), rf('Club', clubName(r.clubId)))}
    ${pair(stageLine('Arrival', r.arrival), e?.attendanceMode === 'ArrivalAndCheckpoint' ? stageLine('Checkpoint', r.checkpoint) : rf('Checkpoint', 'Not needed'))}
    ${pair(rf('Phone', r.deviceId), rf('Points', reversal ? `${signed(award?.points ?? 0)} then ${signed(reversal.points)}` : award ? `${signed(award.points)} paid` : 'None paid'))}
    ${r.flagged ? rf('Why it was flagged', r.flagged) : ''}
    ${r.rejectReason ? rf('Rejected by the office', r.rejectReason) : reversal ? rf('Points revoked', reversal.reason ?? 'Revoked in ledger') : ''}
    <p class="small-text">attendance / ${esc(r.id)}</p>`;
  const foot = status === 'Rejected' ? '' : status === 'Under review'
    ? `<button class="btn primary full" data-act="open-reject" data-id="${esc(r.id)}">${icon('gavel')}Decide</button>`
    : `<button class="btn danger-soft full" data-act="open-reject" data-id="${esc(r.id)}">${icon('block')}Invalidate this record</button>`;
  return drawer(`attendance / ${r.id}`, 'Attendance record', body, foot);
}

function membershipEditor(rows, addForm) {
  return `<div style="display:flex;flex-direction:column;gap:6px">${rows || '<p class="small-text">No seats yet.</p>'}</div>${addForm}`;
}
function seatRow(key, title, meta, seat) {
  return `<div class="member-row">
    ${copy(title, meta)}
    <select class="select" id="role-${esc(key)}" data-bind aria-label="Role">${ROLES.map((r) => `<option value="${r}"${(ui.form[`role-${key}`] ?? seat.role) === r ? ' selected' : ''}>${r}</option>`).join('')}</select>
    <input class="input" id="pos-${esc(key)}" data-bind placeholder="Position" aria-label="Position" value="${val(`pos-${key}`, seat.position ?? '')}" maxlength="60" />
    <button class="btn sm secondary" data-act="seat-save" data-key="${esc(key)}" ${ui.busy ? 'disabled' : ''}>Save</button>
    <button class="round-btn sm" data-act="seat-remove" data-key="${esc(key)}" title="Remove from club" aria-label="Remove from club">${icon('person_remove', 18)}</button>
  </div>`;
}
const noteField = () => `<div class="form-field"><label class="label" for="note">Note for the change log</label>
  <textarea id="note" class="textarea" data-bind maxlength="300" placeholder="Why this change? Optional.">${val('note')}</textarea></div>`;

function userDrawer(u) {
  if (!u) return missing('User');
  const role = accountRole(u.id);
  const seats = membershipsOf(u.id);
  const free = [...store.clubs.values()].filter((c) => !seats.some((s) => s.clubId === c.id)).sort(byText((c) => c.name));
  const rows = seats.map((s) => seatRow(`${s.clubId}|${u.id}`, clubName(s.clubId), `clubs / ${s.clubId}`, s)).join('');
  const add = free.length ? `<div class="add-member"><span class="eyebrow">Add to a club</span>
    <div class="row-8"><select class="select" id="add-club" data-bind aria-label="Club"><option value="">Choose a club</option>${free.map((c) => `<option value="${esc(c.id)}"${ui.form['add-club'] === c.id ? ' selected' : ''}>${esc(c.name)}</option>`).join('')}</select>
    <select class="select" id="add-role" data-bind style="width:130px" aria-label="Role">${ROLES.map((r) => `<option value="${r}"${(ui.form['add-role'] ?? 'committee') === r ? ' selected' : ''}>${r}</option>`).join('')}</select></div>
    <div class="row-8"><input class="input" id="add-pos" data-bind placeholder="Position, for example Treasurer" value="${val('add-pos')}" maxlength="60" />
    <button class="btn sm primary" data-act="seat-add-user" data-id="${esc(u.id)}" ${ui.busy ? 'disabled' : ''}>Add</button></div></div>` : '';
  const body = `
    <div class="row-gap">${badge(role, role === 'Admin' ? 'navy' : role === 'Committee' ? 'teal' : 'grey', null)}</div>
    <p class="big-title">${esc(u.displayName)}</p>
    <p class="body-text">${esc(u.email ?? '')}</p>
    <div class="hairline"></div>
    ${pair(rf('Student ID', u.studentId ?? (store.admins.has(u.id) ? 'Staff' : '-')), rf('Points', usersPoints(u.id)))}
    ${pair(rf('Phone bound', u.deviceBoundAt ? fmtWhen(ms(u.deviceBoundAt)) : 'No phone yet'), rf('Interests', (u.interests ?? []).join(', ') || '-'))}
    <div class="hairline"></div>
    <span class="eyebrow">Club seats</span>
    <p class="small-text">Owner and committee run events. A scanner only runs check-in. The app reads these seats at sign-in.</p>
    ${membershipEditor(rows, add)}
    ${noteField()}
    <p class="small-text">Sign-in accounts are created and deleted in Firebase Authentication: a browser has no Admin SDK, so this console cannot delete them.${store.admins.has(u.id) ? ' Office access (admins) is granted in the Firebase console.' : ''}</p>
    <p class="small-text">users / ${esc(u.id)}</p>`;
  return drawer(`users / ${u.id}`, 'Edit user', body);
}

function clubDrawer(c) {
  if (!c) return missing('Club');
  const members = clubMembers(c.id);
  const free = [...store.users.values()].filter((u) => !members.some((m) => m.uid === u.id) && !store.admins.has(u.id)).sort(byText((u) => u.displayName));
  const rows = members.map((m) => seatRow(`${c.id}|${m.uid}`, userName(m.uid), m.email ?? m.uid, m)).join('');
  const add = `<div class="add-member"><span class="eyebrow">Add a committee account</span>
    <select class="select" id="add-user" data-bind aria-label="User"><option value="">Choose a user</option>${free.map((u) => `<option value="${esc(u.id)}"${ui.form['add-user'] === u.id ? ' selected' : ''}>${esc(u.displayName)} · ${esc(u.email ?? u.id)}</option>`).join('')}</select>
    <div class="row-8"><select class="select" id="add-role" data-bind style="width:130px" aria-label="Role">${ROLES.map((r) => `<option value="${r}"${(ui.form['add-role'] ?? 'committee') === r ? ' selected' : ''}>${r}</option>`).join('')}</select>
    <input class="input" id="add-pos" data-bind placeholder="Position" value="${val('add-pos')}" maxlength="60" />
    <button class="btn sm primary" data-act="seat-add-club" data-id="${esc(c.id)}" ${ui.busy ? 'disabled' : ''}>Add</button></div></div>`;
  const events = clubEvents(c.id).sort((a, b) => ms(b.start) - ms(a.start)).slice(0, 5)
    .map((e) => `<a class="coll-row" href="#/events/${encodeURIComponent(e.id)}">${icon('event')}<span class="n">${esc(e.title)}</span><span class="c">${esc(statusLabel(e.reviewStatus))}</span>${icon('chevron_right')}</a>`).join('');
  const body = `
    <p class="big-title">${esc(c.name)}</p>
    ${pair(rf('Contact', c.contact), rf('Events', clubEvents(c.id).length))}
    <div class="hairline"></div>
    <span class="eyebrow">Committee accounts</span>
    <p class="small-text">One personal account per person, no shared club login. The rules check these seats on every committee write.</p>
    ${membershipEditor(rows, add)}
    ${noteField()}
    <div class="hairline"></div>
    <span class="eyebrow">Latest events</span>
    <div>${events || '<p class="small-text">No submitted events yet.</p>'}</div>
    <p class="small-text">clubs / ${esc(c.id)}</p>`;
  return drawer(`clubs / ${c.id}`, 'Club', body);
}

function bookingDrawer(b) {
  if (!b) return missing('Booking');
  const e = eventOf(b.eventId);
  const o = bookingOutcome(b);
  const status = bookingStatus(b);
  const body = `
    <div class="row-gap">${badge(bookingStatusLabel(status))}${o.badge ? badge(o.badge) : ''}</div>
    <p class="big-title">${esc(b.name ?? userName(b.userId))}</p>
    <p class="body-text">${esc(e?.title ?? b.eventId)} · ${esc(fmtDay(ms(e?.start)))}</p>
    <div class="hairline"></div>
    ${pair(rf('Student ID', b.studentId), rf('Booked', `${fmtDate(ms(b.createdAt))}, ${fmtTime(ms(b.createdAt))}`))}
    ${pair(rf('Club', clubName(b.clubId)), rf('Attendance outcome', o.badge ?? o.text))}
    ${o.id ? `<a class="text-link" href="#/attendance/${encodeURIComponent(o.id)}">Open the attendance record${icon('chevron_right')}</a>` : ''}
    <p class="small-text">bookings / ${esc(b.id)}. Bookings are changed by students in the app; the office only reads them.</p>`;
  return drawer(`bookings / ${b.id}`, 'Booking', body);
}

function ledgerDrawer(l) {
  if (!l) return missing('Ledger entry');
  const reversal = l.points > 0 ? reversalOf(l.eventId, l.userId) : null;
  const body = `
    <div class="row-gap">${badge(l.points < 0 ? 'Revoked' : 'Credited')}</div>
    <p class="big-title">${esc(signed(l.points))} pts · ${esc(userName(l.userId))}</p>
    <p class="body-text">${esc(l.eventTitle ?? l.eventId)}</p>
    <div class="hairline"></div>
    ${pair(rf('Reason', l.reason), rf('Created', `${fmtDate(ms(l.createdAt))}, ${fmtTime(ms(l.createdAt))}`))}
    ${pair(rf('Event date', l.eventDate), rf('Student ID', store.users.get(l.userId)?.studentId))}
    ${reversal ? rf('Revoked', `${signed(reversal.points)} on ${fmtDate(ms(reversal.createdAt))}: ${reversal.reason}`) : ''}
    <p class="small-text">ledger / ${esc(l.id)}. The ledger is append-only: nobody can edit or delete an entry.</p>`;
  const foot = l.points > 0 && !reversal ? `<button class="btn danger-soft full" data-act="open-revoke" data-id="${esc(l.id)}">${icon('remove_circle')}Revoke these points</button>` : '';
  return drawer(`ledger / ${l.id}`, 'Ledger entry', body, foot);
}

const PATH_PAGE = { events: 'events', attendance: 'attendance', users: 'users', ledger: 'ledger', clubs: 'clubs', bookings: 'bookings' };
function auditDrawer(a) {
  if (!a) return missing('Change');
  const [coll, id] = a.path.split('/');
  const body = `
    <p class="big-title">${esc(a.label)}</p>
    <p class="body-text">${esc(changeLine(a))}</p>
    <div class="hairline"></div>
    ${pair(rf('When', `${fmtDate(ms(a.at))}, ${fmtTime(ms(a.at))}`), rf('By', a.byName ?? a.by))}
    ${pair(rf('Record', a.path), rf('Detail', a.detail))}
    ${rf('Reason', a.reason || '-')}
    ${PATH_PAGE[coll] ? `<a class="text-link" href="#/${PATH_PAGE[coll]}/${encodeURIComponent(id)}">Open the record${icon('chevron_right')}</a>` : ''}
    <p class="small-text">auditLog / ${esc(a.id)}. Change log entries cannot be edited or deleted.</p>`;
  const foot = canUndo(a) ? `<button class="btn secondary full" data-act="undo" data-id="${esc(a.id)}">${icon('undo')}Undo this change</button>` : '';
  return drawer(`Change log · ${a.area}`, 'Change', body, foot);
}

// ---- Dialogs (B5 and friends) -----------------------------------------------------------------

function dialog({ tile = 'warning', neutral = false, eyebrow, title, context, body, actions }) {
  return `<div class="scrim" data-act="close-dialog"></div>
    <div class="dialog-wrap"><div class="dialog" role="alertdialog" aria-modal="true" aria-labelledby="dialog-heading">
      <div class="dialog-head"><div class="warn-tile${neutral ? ' neutral' : ''}">${icon(tile, 20)}</div>
        <div class="dialog-title"><span class="eyebrow">${esc(eyebrow)}</span><h2 id="dialog-heading" class="t" tabindex="-1">${esc(title)}</h2>${context ? `<span class="m">${esc(context)}</span>` : ''}</div>
        <button class="round-btn sm" data-act="close-dialog" aria-label="Close">${icon('close', 18)}</button></div>
      <div class="dialog-body">${body}</div>
      <div class="dialog-actions">${actions}</div>
    </div></div>`;
}
const evRow = (ic, t) => `<div class="ev-row">${icon(ic)}<span>${esc(t)}</span></div>`;
const reasonField = (label, helper) => {
  const error = ui.form.dialogError;
  return `<div class="form-field"><label class="label" for="reason">${esc(label)}</label>
    <textarea id="reason" class="textarea tall" data-bind maxlength="300" aria-describedby="reason-help"${error ? ' aria-invalid="true"' : ''} placeholder="Write the reason the student will see">${val('reason')}</textarea>
    <p id="reason-help" class="helper${error ? ' error' : ''}"${error ? ' role="alert"' : ''}>${esc(error ?? helper)}</p></div>`;
};

function rejectDialog(r) {
  if (!r) return '';
  const e = eventOf(r.eventId);
  const u = store.users.get(r.userId);
  const award = awardOf(r.eventId, r.userId);
  const paid = award && !reversalOf(r.eventId, r.userId) ? award.points : 0;
  const flagged = attendanceStatus(r) === 'Under review';
  const first = (u?.displayName ?? 'The student').split(' ')[0];
  const evidence = [
    r.flagged ? evRow('flag', r.flagged) : null,
    evRow('login', r.arrival ? `Arrival scanned ${fmtTime(ms(r.arrival.receivedAt))} by ${r.arrival.method === 'code' ? 'backup code' : 'QR'}${r.arrival.offline ? ', saved offline' : ''}.` : 'No arrival scan.'),
    e?.attendanceMode === 'ArrivalAndCheckpoint' ? evRow('where_to_vote', r.checkpoint ? `Checkpoint scanned ${fmtTime(ms(r.checkpoint.receivedAt))}.` : 'Checkpoint scan missing.') : null,
    evRow('devices', `Phone ${r.deviceId ?? 'unknown'}.`),
  ].filter(Boolean).join('');
  const body = `
    <div class="evidence"><span class="eyebrow">${flagged ? 'Why this was flagged' : 'What was recorded'}</span>${evidence}</div>
    <div class="effects"><span class="eyebrow">What happens next</span>
      ${evRow('stars', paid ? `${paid} pts are removed in the points ledger.` : 'No points were paid, so the ledger does not change.')}
      ${evRow('local_fire_department', 'The streak and stamps are recalculated.')}
      ${evRow('history', `${first} sees your reason in their attendance history.`)}
    </div>
    ${reasonField('Reason for the correction *', 'Shown to the student and saved to the change log.')}`;
  const actions = `
    <button class="btn secondary" data-act="${flagged ? 'keep' : 'close-dialog'}" data-id="${esc(r.id)}" ${ui.busy ? 'disabled' : ''}>Keep attendance</button>
    <button class="btn danger" data-act="reject" data-id="${esc(r.id)}" ${ui.busy ? 'disabled' : ''}>${icon('block')}${paid ? 'Invalidate and revoke points' : 'Invalidate attendance'}</button>`;
  return dialog({
    eyebrow: 'Attendance correction', title: paid ? `Invalidate attendance and revoke ${paid} points?` : 'Invalidate this attendance?',
    context: `${u?.displayName ?? r.userId} · ${u?.studentId ?? '-'} · ${e?.title ?? r.eventId}, ${fmtDay(ms(e?.start))}`, body, actions,
  });
}

function revokeDialog(l) {
  if (!l) return '';
  const u = store.users.get(l.userId);
  const body = `
    <div class="evidence"><span class="eyebrow">Entry</span>
      ${evRow('stars', `${signed(l.points)} pts credited ${fmtDate(ms(l.createdAt))} for ${l.reason ?? 'attendance'}.`)}
      ${evRow('receipt_long', `ledger / ${l.id}`)}</div>
    <div class="effects"><span class="eyebrow">What happens next</span>
      ${evRow('add_circle', `A new −${l.points} entry is added. This entry stays as it is.`)}
      ${evRow('local_fire_department', 'The student\'s total, streak and stamps are recalculated.')}
    </div>
    ${reasonField('Reason for the reversal *', 'Shown to the student in Recent points and saved to the change log.')}`;
  return dialog({
    eyebrow: 'Points correction', title: `Revoke ${l.points} points?`,
    context: `${u?.displayName ?? l.userId} · ${u?.studentId ?? '-'} · ${l.eventTitle ?? l.eventId}`, body,
    actions: `<button class="btn secondary" data-act="close-dialog">Keep points</button>
      <button class="btn danger" data-act="revoke" data-id="${esc(l.id)}" ${ui.busy ? 'disabled' : ''}>${icon('remove_circle')}Revoke points</button>`,
  });
}

function addClubDialog() {
  const error = ui.form.dialogError;
  const body = `
    <div class="form-field"><label class="label" for="club-name">Club name</label><input id="club-name" class="input" data-bind maxlength="80" value="${val('club-name')}" placeholder="Chess Club" /></div>
    <div class="form-field"><label class="label" for="club-id">Club ID</label><input id="club-id" class="input" data-bind maxlength="40" value="${val('club-id')}" placeholder="chess-club" />
      <p class="helper">Lower-case letters, digits and dashes. It can't be changed later.</p></div>
    <div class="form-field"><label class="label" for="club-contact">Contact email</label><input id="club-contact" class="input" data-bind maxlength="120" value="${val('club-contact')}" placeholder="chess@nottingham.edu.my" /></div>
    ${error ? `<p id="club-help" class="helper error" role="alert">${esc(error)}</p>` : ''}
    <p class="small-text">Add committee accounts from the club after it is created.</p>`;
  return dialog({
    tile: 'groups', neutral: true, eyebrow: 'Clubs', title: 'Add a club', body,
    actions: `<button class="btn secondary" data-act="close-dialog">Cancel</button><button class="btn primary" data-act="create-club" ${ui.busy ? 'disabled' : ''}>${icon('add')}Add club</button>`,
  });
}

function helpDialog() {
  const body = `<div class="effects">
    ${evRow('keyboard', 'Press / to search any record by name, ID or reference.')}
    ${evRow('history', 'Every decision is written together with a change log entry, which nobody can edit or delete.')}
    ${evRow('person_off', 'Sign-in accounts can\'t be created or deleted here: that needs the Admin SDK, which only runs on a server.')}
    ${evRow('admin_panel_settings', 'Office access is granted by adding admins/{uid} in the Firebase console.')}
    ${evRow('cloud_off', 'No uploads: Cloud Storage is not part of the free plan, so attachments are file names only.')}
    ${usingEmulators ? evRow('dns', 'Connected to the local Firebase emulators, not the live project.') : ''}
  </div>`;
  return dialog({ tile: 'help', neutral: true, eyebrow: 'Help', title: 'How the console works', body, actions: '<button class="btn primary" data-act="close-dialog">Got it</button>' });
}

export function overlay() {
  const d = ui.dialog;
  if (d?.kind === 'reject') return rejectDialog(store.attendance.get(d.id));
  if (d?.kind === 'revoke') return revokeDialog(store.ledger.get(d.id));
  if (d?.kind === 'add-club') return addClubDialog();
  if (d?.kind === 'help') return helpDialog();
  if (!ui.id) return '';
  const id = ui.id;
  switch (ui.page) {
    case 'events': return eventDrawer(store.events.get(id));
    case 'attendance': {
      const r = store.attendance.get(id);
      return r && attendanceStatus(r) === 'Under review' ? rejectDialog(r) : attendanceDrawer(r);
    }
    case 'users': return userDrawer(store.users.get(id));
    case 'clubs': return clubDrawer(store.clubs.get(id));
    case 'bookings': return bookingDrawer(store.bookings.get(id));
    case 'ledger': return ledgerDrawer(store.ledger.get(id));
    case 'changes': return auditDrawer(store.audit.find((a) => a.id === id));
    default: return '';
  }
}

export function toast() {
  return ui.toast ? `<div class="toast${ui.toast.error ? ' error' : ''}" role="status">${esc(ui.toast.text)}</div>` : '';
}
