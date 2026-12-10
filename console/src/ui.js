// Small view helpers: escaping, icons, badges, dates in Malaysia time, CSV export.

/** Every value from Firestore goes through this: event titles and reasons are typed by students and clubs. */
export function esc(value) {
  return String(value ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

export const icon = (name, size = 16) => `<span class="ms ms-${size}" aria-hidden="true">${name}</span>`;

const BADGE = {
  'Pending review': ['gold', 'schedule'], 'Under review': ['gold', 'flag'], 'Changes requested': ['grey', 'edit_note'],
  Approved: ['teal', 'check'], Verified: ['teal', 'check'], Credited: ['teal', 'add_circle'], Rejected: ['red', 'block'],
  Revoked: ['red', 'remove_circle'], Incomplete: ['grey', 'clock_loader_40'], Booked: ['grey', 'confirmation_number'],
  Waitlisted: ['gold', 'hourglass_top'], Cancelled: ['grey', 'event_busy'], 'No-show': ['gold', 'person_off'], Draft: ['grey', 'draft'],
};
export function badge(label, kind, iconName) {
  const [k, i] = BADGE[label] ?? ['grey', null];
  const ic = iconName === undefined ? i : iconName;
  return `<span class="badge ${kind ?? k}">${ic ? icon(ic, 12) : ''}${esc(label)}</span>`;
}

export const ZONE = 'Asia/Kuala_Lumpur'; // the app's Policy.ZONE (UTC+8)
const partsOf = (ms, opts) => Object.fromEntries(
  new Intl.DateTimeFormat('en-GB', { timeZone: ZONE, ...opts }).formatToParts(new Date(ms)).map((p) => [p.type, p.value]));

export function fmtDay(ms) {
  if (!ms) return '-';
  const p = partsOf(ms, { weekday: 'short', day: 'numeric', month: 'short', year: 'numeric' });
  return `${p.weekday} ${p.day} ${p.month} ${p.year}`;
}
export function fmtDate(ms) {
  if (!ms) return '-';
  const p = partsOf(ms, { day: 'numeric', month: 'short', year: 'numeric' });
  return `${p.day} ${p.month} ${p.year}`;
}
export function fmtTime(ms) {
  if (!ms) return '-';
  const p = partsOf(ms, { hour: '2-digit', minute: '2-digit', hourCycle: 'h23' });
  return `${p.hour}:${p.minute}`;
}
export const dayKey = (ms) => { const p = partsOf(ms, { year: 'numeric', month: '2-digit', day: '2-digit' }); return `${p.year}-${p.month}-${p.day}`; };

/** "Today, 09:02", "Yesterday, 18:20" or "17 Nov, 21:40". */
export function fmtWhen(ms) {
  if (!ms) return '-';
  const today = dayKey(Date.now());
  const yesterday = dayKey(Date.now() - 86_400_000);
  const k = dayKey(ms);
  if (k === today) return `Today, ${fmtTime(ms)}`;
  if (k === yesterday) return `Yesterday, ${fmtTime(ms)}`;
  const p = partsOf(ms, { day: 'numeric', month: 'short' });
  return `${p.day} ${p.month}, ${fmtTime(ms)}`;
}
export const fmtNum = (n) => Number(n ?? 0).toLocaleString('en-GB');
export const initials = (name) => String(name ?? '?').split(/\s+/).filter(Boolean).slice(0, 2).map((w) => w[0].toUpperCase()).join('') || '?';
export const signed = (n) => (n > 0 ? `+${n}` : n < 0 ? `−${Math.abs(n)}` : '0');

export function csvCell(v) {
  let s = String(v ?? '');
  if (/^[=+\-@\t\r]/.test(s)) s = `'${s}`; // stop spreadsheet formulas in typed text
  return /[",\r\n]/.test(s) ? `"${s.replace(/"/g, '""')}"` : s;
}

export function formatCsv(header, rows) {
  return [header, ...rows].map((r) => r.map(csvCell).join(',')).join('\r\n');
}

export function downloadCsv(filename, header, rows) {
  const text = formatCsv(header, rows);
  const url = URL.createObjectURL(new Blob([`\uFEFF${text}`], { type: 'text/csv;charset=utf-8' }));
  const a = Object.assign(document.createElement('a'), { href: url, download: filename });
  a.click();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}
