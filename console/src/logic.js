// Pure derivations shared between the office console UI and Node unit tests (no Firebase/DOM imports).
export const OFFLINE_UPLOAD_WINDOW_MS = 2 * 3_600_000;
const DAY_MS = 86_400_000;

export const ms = (t) => (t?.toMillis ? t.toMillis() : t instanceof Date ? t.getTime() : typeof t === 'number' ? t : 0);

/** Under review, Rejected, Verified or Incomplete, matching the Android app and ledger reversals. */
export function attendanceStatus(rec, event, reversal) {
  if (!rec) return null;
  if (rec.rejectReason || reversal) return 'Rejected';
  if (rec.flagged) return 'Under review';
  const needsCheckpoint = event?.attendanceMode === 'ArrivalAndCheckpoint';
  if (rec.arrival && (!needsCheckpoint || rec.checkpoint)) return 'Verified';
  return 'Incomplete';
}

/** Effective booking status, matching FirebaseRepositories.deriveBooking in the Android app. */
export function effectiveBookingStatus(booking, event, attendance, now = Date.now()) {
  const raw = booking?.status;
  const active = raw === 'booked' || raw === 'waitlisted';
  if (event?.state === 'Cancelled' && active) return 'cancelled';
  const base = ms(event?.checkInClosedAt) || ms(event?.end);
  const deadline = event?.state === 'CheckInOpen' || !base ? null : base + OFFLINE_UPLOAD_WINDOW_MS;
  if (raw === 'booked' && !attendance?.arrival && deadline !== null && now > deadline) return 'no_show';
  return raw;
}

/** Whole days the oldest pending submission with a valid submittedAt timestamp has waited. */
export function oldestWaitDays(pending, now = Date.now()) {
  const times = pending.map((e) => ms(e.submittedAt)).filter((t) => t > 0);
  if (!times.length) return null;
  return Math.max(0, Math.floor((now - Math.min(...times)) / DAY_MS));
}

/** Non-cancelled approved or pending events starting in [wStart, wEnd). */
export function eventsThisWeek(events, wStart, wEnd) {
  return events.filter((e) => ['Approved', 'PendingReview'].includes(e.reviewStatus)
    && e.state !== 'Cancelled' && ms(e.start) >= wStart && ms(e.start) < wEnd);
}

export function seatKeyOf(entry, audit) {
  const u = entry?.undo ?? audit.find((a) => a.id === entry?.undoes)?.undo;
  return u?.kind === 'member' ? `${u.clubId}|${u.uid}` : null;
}

/** Only the newest change to a club seat can be undone, and only once. */
export function canUndoEntry(entry, audit) {
  if (entry?.undo?.kind !== 'member') return false;
  const key = seatKeyOf(entry, audit);
  const newest = audit.find((a) => seatKeyOf(a, audit) === key);
  return newest?.id === entry.id;
}
