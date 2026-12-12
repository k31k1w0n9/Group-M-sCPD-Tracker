[s-CPD overview](../../README.md) · **10. Backend on the free Firebase plan**

## 10. Backend on the free Firebase plan

The project had no budget, so the backend runs on Firebase's no-cost **Spark** plan. Spark includes Authentication, Cloud Firestore, security rules and Hosting. It does **not** include Cloud Functions or new Cloud Storage buckets, which need the paid Blaze plan.

Part 1 put the server-side checks in Cloud Functions. This section shows where each check lives now. The main idea: **Firestore security rules run on Google's servers, not on the phone**, so the phone can't skip them. Rules can:

- read any document with `get()`, including a document the student is not allowed to read (we use this to check signed QR codes against a secret the student never sees);
- use `request.time`, the server's clock, so the phone clock is never trusted;
- compute `hashing.sha256(...)`, so they can re-derive a QR signature or a backup code;
- use `getAfter()` to check that a batched write is consistent (for example, a new booking and the event's `bookedCount + 1` are written together, or neither is).

### Where each server job lives now

| Job (Part 1 design) | Free replacement | What we give up |
|---|---|---|
| Sign-in, sessions | Firebase Auth (email and password). The SDK keeps the session on disk, so it survives the app being killed when a permission is revoked. | Nothing |
| Club roles in the auth token (custom claims) | Rules read `clubs/{clubId}/members/{uid}` with `exists()` on every committee write. | One extra document read per committee write (free quota: 50,000 reads a day) |
| Capacity check in a transaction | The booking and `events/{id}.bookedCount + 1` go in one batch. Rules use `getAfter()` to check that both changed together and the count stays at or below capacity. | Nothing |
| Waitlist order | `events/{id}.waitlist` is an ordered list of user IDs. When a booked student cancels, the same batch must give the place to `waitlist[0]`. Rules check the order. | Nothing |
| Signed rotating QR | The committee phone makes a random secret when it opens check-in and stores it in `eventSecrets/{eventId}`, which only club members can read. QR = `SCPD2|event|stage|window|sha256(secret\|event\|stage\|window)`. Rules re-compute the hash and check that the window matches the server clock. | A committee member could leak their own event's secret. They already run that check-in, so this is the same trust as before. |
| Backup code and the 5-attempt limit | The code is the first 6 digits of a second hash. Before each try the phone must write `codeAttempts/{event_uid}` with `count + 1`, and rules cap it at 5. The claim is only accepted if it matches the attempt that was written. | Nothing |
| One phone, one account | `users/{uid}.deviceId` binds an account to a phone (24-hour cooldown to switch, checked against `request.time`). `deviceUse/{event_device}` records the first account to use a phone at an event. A second account on the same phone can only save its claim as **Under review**, and the flag is added to the first account's record too. | A student can reinstall to get a new install ID, but then the 24-hour cooldown applies. |
| Points awarded once | The award is written by the student's phone as `ledger/{event_uid_award}`. Rules allow it only if the attendance record is complete, not flagged, the event awards points and the student is not in the organising club. The fixed document ID means a second award can't exist. | Nothing |
| Points held while under review | The app leaves out the points of any event whose record is flagged. When the office clears the flag, the app writes the award. | Nothing |
| No-show after the sync deadline | Worked out when read: a booking with no verified arrival, 2 hours after check-in closed, shows as **No-show**. | The no-show pause is checked on the phone only (stated limit) |
| 5 active bookings, schedule clash | Checked on the phone (`BookingRules`), as before. | Rules can't run a query, so a modified app could skip these two (stated limit). Capacity is still enforced on the server. |
| Push notifications (FCM from a function) | Booking reminders are scheduled on the phone with WorkManager, so they fire even when the app is closed. For changes made elsewhere (an event cancelled, the checkpoint opening, a waitlist place), the app listens to Firestore and raises **local** notifications. | Those change alerts appear only while the app is running, or when it is next opened |
| Poster images (Cloud Storage) | Posters are the built-in art styles (Teal, Gold, bundled photos). | No custom poster uploads |
| s-CPD office review console | A desktop web app in [`console/`](../../console/README.md) on the same Firebase project. Every office decision is written in one transaction with an `auditLog` entry, which the rules keep admin-only and append-only. Accounts in `admins/{uid}` can do everything in the rules. | A browser has no Admin SDK, so creating or deleting accounts and granting office access stay in the Firebase console. No file attachments, because Cloud Storage isn't on the free plan |

### Offline

- **Student offline.** A scan goes into a Room table on the phone (`pending_scans`) and shows as **Saved on phone**. WorkManager uploads it once the phone is online, even if the app was closed. The upload is marked `offline: true`. Rules accept it only if the code was issued during the check-in session and it arrives within **2 hours** of check-in closing. Backup codes need internet.
- **Committee offline.** The phone already holds the session secret, so it keeps showing fresh codes. It also stores the difference between its clock and the server's, measured when check-in opened, so the codes stay in step with `request.time`.
- **Reading offline.** Firestore keeps a cache on disk, so Explore and My Events still show the last data.

### Collections

| Collection | Who writes it |
|---|---|
| `users/{uid}` | The office creates it. The student updates only their interests and device binding. |
| `admins/{uid}` | Added by hand in the Firebase console. The rules refuse every client write. |
| `clubs/{clubId}` and `clubs/{clubId}/members/{uid}` (`role`: owner, committee or scanner) | The office |
| `events/{eventId}` | Club members (draft, submit, withdraw, cancel, check-in state). Students change only `bookedCount` and `waitlist`, through a booking batch. The office approves or rejects. |
| `eventSecrets/{eventId}` | Club members |
| `bookings/{eventId_uid}` | The student. One document per student per event. |
| `attendance/{eventId_uid}` | The student, one stage at a time, checked by the rules |
| `codeAttempts/{eventId_uid}`, `deviceUse/{eventId_deviceId}` | The student, checked by the rules |
| `ledger/{entryId}` | The student (award only). The office (reversals). |

### Deployment and builds

The live backend is the Firebase project `scpd-tracker`, with Firestore in `asia-southeast1` (Singapore), the closest region to Malaysia. Delete protection is on. The rules and indexes in `firebase/` are deployed with `npx firebase deploy --only firestore`, and `firebase/scripts/seed.mjs` loads the demo accounts and events.

| Build | Backend | Used for |
|---|---|---|
| `installDebug` (default) | In-memory fake backend | Unit and UI tests, so tests never touch real data |
| `installDebug -Pscpd.backend=firebase` | Firebase Local Emulator Suite (`demo-scpd`) | Rules tests and development |
| `installDebug -Pscpd.firebase.target=live` | `scpd-tracker` | Manual testing against the real backend |
| `assembleRelease` | Always `scpd-tracker`, never the emulators | The signed APK for SQA and the markers |

The project IDs and the release keystore are read from each developer's `~/.gradle/gradle.properties`, so neither is in the repository. Release builds allow HTTPS only; plain HTTP to the emulators is allowed in debug builds only.

### Testing evidence

The rules and unit tests were re-run on 10 Dec 2026. The live check-in and acceptance rows are Moiz's tests from 7 Dec 2026; the other rows are from 3 Dec 2026.

| Check | How | Result |
|---|---|---|
| Security rules | 58 tests in `firebase/test/rules.test.mjs`, run on the Firestore emulator. They cover overbooking, waitlist order, altered and expired QR codes, the backup-code limit, a second account on one phone, backdated phone switches, points awarded twice or for a rejected record, cross-club access, the scanner role, and a check-in left open past the event's end time. | 58 / 58 pass |
| Unit tests | `./gradlew testDebugUnitTest`: domain rules, ViewModels, the fake backend, QR signing (`SessionCodesTest`) and the Room scan queue with WorkManager (`ScanQueueDaoTest`, `ScanSyncWorkerTest`) | 197 / 197 pass |
| End to end on the real backend | `FirebaseBackendSmokeTest` on a Pixel 2 emulator (1080 × 1920, 420 dpi, API 31) against `scpd-tracker`: committee codes, booking and cancelling, live and offline check-in, the +3 award, and a second account on the same phone | Passes |
| Permission revoked while the app is closed | `firebase/scripts/revoke-evidence.sh`: a scan is saved offline, the camera permission is revoked (Android kills the app), and the new process must still be signed in with the scan queued and then uploaded | Passes on the Pixel 2 and the Pixel 7a ([log](evidence-permission-revoked.txt)) |
| Release build | The signed `app-release.apk` installed on the Pixel 2 and signed in against `scpd-tracker` | Signs in and shows the student's points |
| Live check-in on the real backend | Two Pixel 2 emulators (API 31) against `scpd-tracker`, one student and one committee: arrival verified with the 6-digit backup code, the checkpoint QR scanned with Wi-Fi and mobile data off, then uploaded by itself on reconnecting ([screenshots](../images/m3-demo/README.md)) | Passes. The checkpoint showed **Saved on phone** with no points, then both stages became Verified; points went from 9 to 12 and the streak from 3 to 4 weeks |
| Acceptance tests against the user stories | 17 checks from [User stories v2](7-user-stories-v2.md) on the live backend: browsing, booking and cancelling, rotating codes and the checkpoint, the backup code, offline scan and upload, points only after both stages, sign-in for both roles, wrong passwords, the streak, locked approved events and sign-out ([results](acceptance-testing.md)) | 16 pass, 1 blocked: two student accounts on one phone (AS-02), because the emulator's camera preview went black after switching accounts ([issue #3](https://github.com/k31k1w0n9/Group-M-sCPD-Tracker/issues/3)) |
