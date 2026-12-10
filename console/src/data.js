// Firebase connection, the live copy of every collection the office reads, and the office's writes.
// Every write goes in one transaction with an entry in auditLog, so the change log can't miss a decision.
import { initializeApp } from 'firebase/app';
import {
  connectAuthEmulator, getAuth, onAuthStateChanged, signInWithEmailAndPassword, signOut,
} from 'firebase/auth';
import {
  arrayRemove, arrayUnion, collection, connectFirestoreEmulator, doc, getDoc, getFirestore, onSnapshot, runTransaction,
  serverTimestamp,
} from 'firebase/firestore';
import { attendanceStatus as deriveAttendanceStatus, ms } from './logic.js';

export { ms };

const env = import.meta.env;
// `npm run dev` is vite --mode emulator: the local emulators' demo project, which needs no real keys.
export const usingEmulators = env.MODE === 'emulator' || env.VITE_USE_EMULATORS === 'true';
const config = usingEmulators
  ? { apiKey: 'demo-key', authDomain: 'demo-scpd.firebaseapp.com', projectId: env.VITE_FIREBASE_PROJECT_ID ?? 'demo-scpd' }
  : liveConfig();
export const configProblem = !config.apiKey || !config.projectId
  ? 'Firebase settings are missing. Create console/firebase.live.json (see console/README.md).'
  : null;

/** The web app's config: console/firebase.live.json (gitignored, optional), overridden by VITE_FIREBASE_* variables. */
function liveConfig() {
  const file = Object.values(import.meta.glob('../firebase.live.json', { eager: true, import: 'default' }))[0] ?? {};
  return {
    apiKey: env.VITE_FIREBASE_API_KEY ?? file.apiKey,
    authDomain: env.VITE_FIREBASE_AUTH_DOMAIN ?? file.authDomain,
    projectId: env.VITE_FIREBASE_PROJECT_ID ?? file.projectId,
    appId: env.VITE_FIREBASE_APP_ID ?? file.appId,
  };
}

const app = configProblem ? null : initializeApp(config);
export const auth = app ? getAuth(app) : null;
export const db = app ? getFirestore(app) : null;
if (app && usingEmulators) {
  connectAuthEmulator(auth, `http://${env.VITE_AUTH_EMULATOR ?? '127.0.0.1:9099'}`, { disableWarnings: true });
  const [host, port] = (env.VITE_FIRESTORE_EMULATOR ?? '127.0.0.1:8080').split(':');
  connectFirestoreEmulator(db, host, Number(port));
}

export const POINTS_PER_EVENT = 3; // Policy.POINTS_PER_EVENT in the app
export const ROLES = ['owner', 'committee', 'scanner'];

// ---- Session ----------------------------------------------------------------------------------

export const session = { user: null, name: 's-CPD office', denied: null };
let authInFlight = false;
let sessionListener = null;

async function verifyAdminDoc(uid) {
  try {
    const snap = await getDoc(doc(db, 'admins', uid));
    return snap.exists() ? { ok: true, data: snap.data() } : { ok: false, reason: 'denied' };
  } catch (e) {
    return e?.code === 'permission-denied' ? { ok: false, reason: 'denied' } : { ok: false, reason: 'network', error: e };
  }
}

/** Signs in, then checks admins/{uid}. Non-admins are signed out; network errors do not claim account denial. */
export async function signIn(email, password) {
  authInFlight = true;
  session.denied = null;
  try {
    const cred = await signInWithEmailAndPassword(auth, email, password);
    const res = await verifyAdminDoc(cred.user.uid);
    if (!res.ok) {
      await signOut(auth);
      if (res.reason === 'denied') {
        session.denied = 'This account is not an s-CPD office account.';
        throw new Error(session.denied);
      }
      throw new Error('Could not reach Firebase to verify office access. Check your connection and try again.');
    }
    session.user = cred.user;
    session.name = res.data.name || cred.user.email;
  } finally {
    authInFlight = false;
    sessionListener?.(session.user);
  }
}
export const signOutNow = () => {
  session.denied = null;
  return signOut(auth);
};

export function watchSession(onUser) {
  sessionListener = onUser;
  return onAuthStateChanged(auth, async (user) => {
    if (authInFlight) return;
    if (!user) { session.user = null; onUser(null); return; }
    const res = await verifyAdminDoc(user.uid);
    if (!res.ok) {
      if (res.reason === 'denied') {
        session.denied = 'This account is not an s-CPD office account.';
        await signOut(auth);
      } else {
        session.denied = 'Could not reach Firebase to verify office access. Check your connection and reload.';
      }
      session.user = null;
      onUser(null);
      return;
    }
    session.user = user;
    session.name = res.data.name || user.email;
    session.denied = null;
    onUser(user);
  });
}

// ---- Live store -------------------------------------------------------------------------------

export const store = {
  events: new Map(), attendance: new Map(), bookings: new Map(), users: new Map(), ledger: new Map(),
  clubs: new Map(), members: new Map(), admins: new Set(), audit: [], syncedAt: null, error: null,
  online: typeof navigator !== 'undefined' ? navigator.onLine : true,
};
const changeListeners = new Set();
let scheduled = false;
export function onStoreChange(fn) { changeListeners.add(fn); return () => changeListeners.delete(fn); }
function emit() {
  if (scheduled) return;
  scheduled = true;
  requestAnimationFrame(() => { scheduled = false; changeListeners.forEach((fn) => fn()); });
}
export function setOnline(value) { store.online = Boolean(value); emit(); }

const toMap = (snap) => new Map(snap.docs.map((d) => [d.id, { id: d.id, ...d.data() }]));
function synced(snap) { if (!snap.metadata.fromCache) { store.syncedAt = new Date(); store.error = null; } }
function failed(e) { store.error = e.code === 'permission-denied' ? 'The rules refused a read. Is this an office account?' : e.message; emit(); }

let unsubs = [];
const memberUnsubs = new Map();

export function startListening() {
  stopListening();
  const watch = (name, apply) => unsubs.push(onSnapshot(collection(db, name), { includeMetadataChanges: false }, (snap) => {
    apply(snap); synced(snap); emit();
  }, failed));
  watch('events', (s) => { store.events = toMap(s); });
  watch('attendance', (s) => { store.attendance = toMap(s); });
  watch('bookings', (s) => { store.bookings = toMap(s); });
  watch('users', (s) => { store.users = toMap(s); });
  watch('ledger', (s) => { store.ledger = toMap(s); });
  watch('admins', (s) => { store.admins = new Set(s.docs.map((d) => d.id)); });
  watch('auditLog', (s) => {
    store.audit = s.docs.map((d) => ({ id: d.id, ...d.data({ serverTimestamps: 'estimate' }) }))
      .sort((a, b) => ms(b.at) - ms(a.at));
  });
  // Members live in clubs/{clubId}/members. The rules have no collection-group match, so each club is watched.
  watch('clubs', (s) => {
    store.clubs = toMap(s);
    for (const id of store.clubs.keys()) {
      if (memberUnsubs.has(id)) continue;
      memberUnsubs.set(id, onSnapshot(collection(db, 'clubs', id, 'members'), (m) => {
        store.members.set(id, toMap(m)); synced(m); emit();
      }, failed));
    }
    for (const [id, stop] of memberUnsubs) if (!store.clubs.has(id)) { stop(); memberUnsubs.delete(id); store.members.delete(id); }
  });
}

export function stopListening() {
  unsubs.forEach((u) => u()); unsubs = [];
  memberUnsubs.forEach((u) => u()); memberUnsubs.clear();
}

// ---- Derived facts ----------------------------------------------------------------------------

export const userName = (uid) => store.users.get(uid)?.displayName || uid || '-';
export const clubName = (id) => store.clubs.get(id)?.name || [...store.events.values()].find((e) => e.clubId === id)?.clubName || id || '-';
export const awardOf = (eventId, uid) => store.ledger.get(`${eventId}_${uid}_award`) ?? null;
export const reversalOf = (eventId, uid) => store.ledger.get(`${eventId}_${uid}_reversal`) ?? null;

/** Under review, Rejected, Verified or Incomplete, aligned with the app and ledger reversals. */
export function attendanceStatus(rec) {
  if (!rec) return null;
  return deriveAttendanceStatus(rec, store.events.get(rec.eventId), reversalOf(rec.eventId, rec.userId));
}

/** The clubs where this user holds a seat, from clubs/{id}/members (what the rules check). */
export function membershipsOf(uid) {
  const out = [];
  for (const [clubId, members] of store.members) {
    const m = members.get(uid);
    if (m) out.push({ clubId, ...m });
  }
  return out;
}

export function accountRole(uid) {
  if (store.admins.has(uid)) return 'Admin';
  return membershipsOf(uid).length || (store.users.get(uid)?.clubIds ?? []).length ? 'Committee' : 'Student';
}

export const roleName = (role) => ({ owner: 'Committee (owner)', committee: 'Committee', scanner: 'Scanner' }[role] ?? role);
export const statusLabel = (s) => ({
  PendingReview: 'Pending review', ChangesRequested: 'Changes requested', Approved: 'Approved', Rejected: 'Rejected', Draft: 'Draft',
}[s] ?? s);

// ---- Writes -----------------------------------------------------------------------------------

function need(cond, message) { if (!cond) throw new Error(message); }
const clean = (s) => (s ?? '').trim();

function audit(tx, entry) {
  tx.set(doc(collection(db, 'auditLog')), {
    at: serverTimestamp(), by: session.user.uid, byName: session.name,
    area: entry.area, path: entry.path, label: entry.label, from: entry.from ?? null, to: entry.to ?? null,
    detail: entry.detail ?? null, reason: entry.reason ?? null, undo: entry.undo ?? null, undoes: entry.undoes ?? null,
  });
}

/** Approve, ask for changes, or reject a submitted event. Feedback is required unless approving. */
export async function reviewEvent(eventId, decision, feedback) {
  const comment = clean(feedback);
  need(['Approved', 'ChangesRequested', 'Rejected'].includes(decision), 'Unknown decision.');
  need(decision === 'Approved' || comment.length >= 3, 'Write feedback for the club first (at least 3 characters).');
  need(comment.length <= 1000, 'Feedback is limited to 1,000 characters.');
  const ref = doc(db, 'events', eventId);
  await runTransaction(db, async (tx) => {
    const snap = await tx.get(ref);
    need(snap.exists(), 'This event no longer exists.');
    const e = snap.data();
    need(e.reviewStatus === 'PendingReview', `This event is already ${statusLabel(e.reviewStatus).toLowerCase()}.`);
    tx.update(ref, { reviewStatus: decision, reviewComment: comment || null });
    audit(tx, {
      area: 'events', path: `events/${eventId}`, label: e.title, from: 'Pending review', to: statusLabel(decision), reason: comment || null,
      detail: decision === 'Approved' ? `Details locked · ${e.pointsRequested ? `${POINTS_PER_EVENT} pts` : 'no points'}`
        : decision === 'ChangesRequested' ? `Feedback sent to ${e.clubName}` : 'Closed, cannot be booked',
    });
  });
}

/** Keeps a flagged record. The student's app pays the +3 the next time it opens (FirebaseAttendanceRepository.reconcileAwards). */
export async function clearFlag(recordId, note) {
  const ref = doc(db, 'attendance', recordId);
  await runTransaction(db, async (tx) => {
    const snap = await tx.get(ref);
    need(snap.exists(), 'This record no longer exists.');
    const r = snap.data();
    need(r.flagged && !r.rejectReason, 'This record is not under review.');
    tx.update(ref, { flagged: null });
    const title = store.events.get(r.eventId)?.title ?? r.eventId;
    audit(tx, {
      area: 'attendance', path: `attendance/${recordId}`, label: userName(r.userId), from: 'Under review', to: 'Verified',
      detail: `${title} · points paid when the student next opens the app`, reason: clean(note) || null,
    });
  });
}

/**
 * Invalidates a record with a reason. If its +3 was already paid, a -3 reversal is added to the ledger
 * (fixed ID, so it can only happen once). The flag stays, and the rules refuse any award for a rejected record.
 */
export async function rejectAttendance(recordId, reasonText) {
  const reason = clean(reasonText);
  need(reason.length >= 3, 'Give a reason (at least 3 characters). The student sees it.');
  need(reason.length <= 300, 'Keep the reason under 300 characters.');
  const ref = doc(db, 'attendance', recordId);
  await runTransaction(db, async (tx) => {
    const snap = await tx.get(ref);
    need(snap.exists(), 'This record no longer exists.');
    const r = snap.data();
    need(!r.rejectReason, 'This record is already rejected.');
    const awardRef = doc(db, 'ledger', `${r.eventId}_${r.userId}_award`);
    const reversalRef = doc(db, 'ledger', `${r.eventId}_${r.userId}_reversal`);
    const [award, reversal] = [await tx.get(awardRef), await tx.get(reversalRef)];
    const before = attendanceStatus({ id: recordId, ...r });
    tx.update(ref, { rejectReason: reason });
    let detail = 'No points had been paid';
    if (award.exists() && !reversal.exists()) {
      const a = award.data();
      tx.set(reversalRef, {
        userId: r.userId, eventId: r.eventId, eventTitle: a.eventTitle, eventDate: a.eventDate, points: -a.points, reason,
        createdAt: serverTimestamp(),
      });
      detail = `Points: −${a.points} in the ledger`;
    }
    audit(tx, { area: 'attendance', path: `attendance/${recordId}`, label: userName(r.userId), from: before, to: 'Rejected', detail, reason });
  });
}

/** Reverses one award in the ledger with a reason. Entries are never edited: the reversal is a new entry. */
export async function revokePoints(entryId, reasonText) {
  const reason = clean(reasonText);
  need(reason.length >= 3, 'Give a reason (at least 3 characters).');
  need(reason.length <= 300, 'Keep the reason under 300 characters.');
  await runTransaction(db, async (tx) => {
    const snap = await tx.get(doc(db, 'ledger', entryId));
    need(snap.exists(), 'This entry no longer exists.');
    const a = snap.data();
    need(a.points > 0, 'Only credited points can be revoked.');
    const reversalRef = doc(db, 'ledger', `${a.eventId}_${a.userId}_reversal`);
    need(!(await tx.get(reversalRef)).exists(), 'These points were already revoked.');
    tx.set(reversalRef, {
      userId: a.userId, eventId: a.eventId, eventTitle: a.eventTitle, eventDate: a.eventDate, points: -a.points, reason,
      createdAt: serverTimestamp(),
    });
    audit(tx, {
      area: 'points', path: `ledger/${entryId}`, label: userName(a.userId), from: `+${a.points} credited`, to: `−${a.points} revoked`,
      detail: a.eventTitle, reason,
    });
  });
}

function seatLabel(uid, clubId, seat) {
  if (seat) return roleName(seat.role);
  return membershipsOf(uid).some((m) => m.clubId !== clubId) ? 'Not a member' : 'Student';
}

/** Adds a user to a club, or changes their role or position. Keeps users/{uid}.clubIds in step for the app. */
export async function setMembership(clubId, uid, role, positionText, reasonText) {
  const position = clean(positionText);
  need(ROLES.includes(role), 'Pick a role: owner, committee or scanner.');
  need(position.length <= 60, 'Keep the position under 60 characters.');
  const memberRef = doc(db, 'clubs', clubId, 'members', uid);
  const userRef = doc(db, 'users', uid);
  await runTransaction(db, async (tx) => {
    const [member, user, club] = [await tx.get(memberRef), await tx.get(userRef), await tx.get(doc(db, 'clubs', clubId))];
    need(club.exists(), 'This club no longer exists.');
    need(user.exists(), 'This user has no profile yet. They need to sign in to the app once.');
    const before = member.exists() ? member.data() : null;
    need(!before || before.role !== role || (before.position ?? '') !== position, 'Nothing to change.');
    const nextSeat = { role, position, email: user.data().email ?? null, addedBy: before?.addedBy ?? session.user.uid };
    tx.set(memberRef, nextSeat);
    tx.update(userRef, { clubIds: arrayUnion(clubId) });
    audit(tx, {
      area: 'users', path: `users/${uid}`, label: user.data().displayName ?? uid, from: seatLabel(uid, clubId, before), to: roleName(role),
      detail: `Club: ${club.data().name}${position ? ` · ${position}` : ''}`, reason: clean(reasonText) || null,
      undo: { kind: 'member', clubId, uid, before, after: nextSeat },
    });
  });
}

export async function removeMembership(clubId, uid, reasonText) {
  const memberRef = doc(db, 'clubs', clubId, 'members', uid);
  const userRef = doc(db, 'users', uid);
  await runTransaction(db, async (tx) => {
    const [member, user, club] = [await tx.get(memberRef), await tx.get(userRef), await tx.get(doc(db, 'clubs', clubId))];
    need(member.exists(), 'This person is not a member any more.');
    tx.delete(memberRef);
    if (user.exists()) tx.update(userRef, { clubIds: arrayRemove(clubId) });
    audit(tx, {
      area: 'users', path: `users/${uid}`, label: user.data()?.displayName ?? uid, from: roleName(member.data().role),
      to: seatLabel(uid, clubId, null), detail: `Removed from ${club.data()?.name ?? clubId}`, reason: clean(reasonText) || null,
      undo: { kind: 'member', clubId, uid, before: member.data(), after: null },
    });
  });
}

/** Puts a membership back the way it was before a logged change. Checks current Firestore state inside the transaction. */
export async function undoChange(entryId) {
  const entry = store.audit.find((a) => a.id === entryId);
  need(entry?.undo?.kind === 'member', 'This change cannot be undone here.');
  need(!store.audit.some((a) => a.undoes === entryId), 'This change was already undone.');
  const { clubId, uid, before } = entry.undo;
  const memberRef = doc(db, 'clubs', clubId, 'members', uid);
  const userRef = doc(db, 'users', uid);
  await runTransaction(db, async (tx) => {
    const [currentMember, user] = [await tx.get(memberRef), await tx.get(userRef)];
    if ('after' in entry.undo) {
      const expected = entry.undo.after;
      const cur = currentMember.exists() ? currentMember.data() : null;
      const same = expected === null
        ? cur === null
        : cur !== null && cur.role === expected.role && (cur.position ?? '') === (expected.position ?? '');
      need(same, 'This club seat has changed since that log entry. Refresh before undoing.');
    }
    if (before) {
      tx.set(memberRef, before);
      if (user.exists()) tx.update(userRef, { clubIds: arrayUnion(clubId) });
    } else {
      tx.delete(memberRef);
      if (user.exists()) tx.update(userRef, { clubIds: arrayRemove(clubId) });
    }
    audit(tx, {
      area: 'users', path: entry.path, label: entry.label, from: entry.to, to: entry.from,
      detail: `Undo: ${entry.detail ?? ''}`.trim(), reason: null, undoes: entryId,
    });
  });
}

export async function addClub(idText, nameText, contactText) {
  const id = clean(idText).toLowerCase();
  const name = clean(nameText);
  const contact = clean(contactText);
  need(/^[a-z0-9][a-z0-9-]{1,39}$/.test(id), 'Club ID: 2-40 lower-case letters, digits or dashes, for example chess-club.');
  need(name.length >= 2 && name.length <= 80, 'Club name: 2-80 characters.');
  need(!contact || /^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(contact), 'Contact must be an email address.');
  const ref = doc(db, 'clubs', id);
  await runTransaction(db, async (tx) => {
    need(!(await tx.get(ref)).exists(), 'A club with this ID already exists.');
    tx.set(ref, { name, contact: contact || null });
    audit(tx, { area: 'clubs', path: `clubs/${id}`, label: name, from: null, to: 'Created', detail: contact || null, reason: null });
  });
}
