import test from 'node:test';
import assert from 'node:assert/strict';
import {
  OFFLINE_UPLOAD_WINDOW_MS, attendanceStatus, canUndoEntry, effectiveBookingStatus, eventsThisWeek, ms, oldestWaitDays,
} from '../src/logic.js';
import { csvCell, esc, formatCsv, initials, signed } from '../src/ui.js';

test('esc, signed, initials escape and format cleanly', () => {
  assert.equal(esc('<script>"&\''), '&lt;script&gt;&quot;&amp;&#39;');
  assert.equal(signed(3), '+3');
  assert.equal(signed(-3), '−3');
  assert.equal(signed(0), '0');
  assert.equal(initials('Aisha Rahman'), 'AR');
  assert.equal(initials(''), '?');
});

test('csvCell and formatCsv block formula prefixes including tab and cr', () => {
  assert.equal(csvCell('=SUM(A1)'), "'=SUM(A1)");
  assert.equal(csvCell('+cmd'), "'+cmd");
  assert.equal(csvCell('-1+1'), "'-1+1");
  assert.equal(csvCell('@evil'), "'@evil");
  assert.equal(csvCell('\tformula'), "'\tformula");
  assert.equal(csvCell('\rformula'), "\"'\rformula\"");
  assert.equal(csvCell('hello, "world"'), '"hello, ""world"""');
  assert.equal(formatCsv(['A', 'B'], [['=1+1', 'ok']]), "A,B\r\n'=1+1,ok");
});

test('attendanceStatus aligns with rejections, ledger reversals, flags and checkpoints', () => {
  const arrivalOnly = { attendanceMode: 'ArrivalOnly' };
  const twoStage = { attendanceMode: 'ArrivalAndCheckpoint' };
  assert.equal(attendanceStatus(null, arrivalOnly, null), null);
  assert.equal(attendanceStatus({ arrival: { t: 1 }, flagged: 'Same phone', rejectReason: 'Duplicate' }, arrivalOnly, null), 'Rejected');
  assert.equal(attendanceStatus({ arrival: { t: 1 } }, arrivalOnly, { points: -3 }), 'Rejected');
  assert.equal(attendanceStatus({ arrival: { t: 1 }, flagged: 'Same phone' }, arrivalOnly, null), 'Under review');
  assert.equal(attendanceStatus({ arrival: { t: 1 } }, arrivalOnly, null), 'Verified');
  assert.equal(attendanceStatus({ arrival: { t: 1 } }, twoStage, null), 'Incomplete');
  assert.equal(attendanceStatus({ arrival: { t: 1 }, checkpoint: { t: 2 } }, twoStage, null), 'Verified');
});

test('effectiveBookingStatus mirrors Android no-show and cancellation rules', () => {
  const start = 1_700_000_000_000;
  const end = start + 2 * 3_600_000;
  const closed = end + 10_000;
  const evOpen = { state: 'CheckInOpen', start, end };
  const evDone = { state: 'CheckInClosed', start, end, checkInClosedAt: closed };
  const evCancelled = { state: 'Cancelled', start, end };

  assert.equal(effectiveBookingStatus({ status: 'waitlisted' }, evOpen, null, closed + OFFLINE_UPLOAD_WINDOW_MS + 1), 'waitlisted');
  assert.equal(effectiveBookingStatus({ status: 'booked' }, evOpen, null, end + OFFLINE_UPLOAD_WINDOW_MS + 1), 'booked');
  assert.equal(effectiveBookingStatus({ status: 'booked' }, evDone, null, closed + OFFLINE_UPLOAD_WINDOW_MS), 'booked');
  assert.equal(effectiveBookingStatus({ status: 'booked' }, evDone, null, closed + OFFLINE_UPLOAD_WINDOW_MS + 1), 'no_show');
  assert.equal(effectiveBookingStatus({ status: 'booked' }, evDone, { arrival: { t: 1 } }, closed + OFFLINE_UPLOAD_WINDOW_MS + 1), 'booked');
  assert.equal(effectiveBookingStatus({ status: 'booked' }, evCancelled, null, start), 'cancelled');
  assert.equal(effectiveBookingStatus({ status: 'waitlisted' }, evCancelled, null, start), 'cancelled');
});

test('oldestWaitDays ignores missing timestamps and computes whole days', () => {
  const now = 1_700_000_000_000;
  assert.equal(oldestWaitDays([], now), null);
  assert.equal(oldestWaitDays([{ submittedAt: null }, {}], now), null);
  assert.equal(oldestWaitDays([{ submittedAt: null }, { submittedAt: { toMillis: () => now - 3.5 * 86_400_000 } }], now), 3);
});

test('eventsThisWeek excludes cancelled and draft events', () => {
  const wStart = 1_700_000_000_000;
  const wEnd = wStart + 7 * 86_400_000;
  const list = [
    { id: '1', reviewStatus: 'Approved', state: 'BookingOpen', start: wStart + 1000 },
    { id: '2', reviewStatus: 'PendingReview', state: 'BookingOpen', start: wStart + 2000 },
    { id: '3', reviewStatus: 'Approved', state: 'Cancelled', start: wStart + 3000 },
    { id: '4', reviewStatus: 'Draft', state: 'BookingOpen', start: wStart + 4000 },
    { id: '5', reviewStatus: 'Approved', state: 'BookingOpen', start: wEnd },
  ];
  assert.deepEqual(eventsThisWeek(list, wStart, wEnd).map((e) => e.id), ['1', '2']);
});

test('canUndoEntry allows only newest member change and never an undone entry', () => {
  const seat = { kind: 'member', clubId: 'cs-society', uid: 'u-1' };
  const older = { id: 'a1', undo: seat };
  const newer = { id: 'a2', undo: seat };
  const nonMember = { id: 'a3', undo: null };
  assert.equal(canUndoEntry(newer, [newer, older, nonMember]), true);
  assert.equal(canUndoEntry(older, [newer, older, nonMember]), false);
  assert.equal(canUndoEntry(nonMember, [newer, older, nonMember]), false);

  const undoneMarker = { id: 'a4', undoes: 'a2' };
  assert.equal(canUndoEntry(newer, [undoneMarker, newer, older]), false);
});

test('ms handles Firestore Timestamp-like objects, Date, numbers, and null', () => {
  assert.equal(ms({ toMillis: () => 1234 }), 1234);
  assert.equal(ms(new Date(5678)), 5678);
  assert.equal(ms(9101), 9101);
  assert.equal(ms(null), 0);
});
