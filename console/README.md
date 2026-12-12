# s-CPD backend console

A desktop web app for the s-CPD office. It talks to the same Firebase project as the Android app (Firestore and
Auth) and follows the Figma design "Admin · Backend console · v3" (screens B1-B10, page "Refined v3").

| Screen | What the office does there |
| --- | --- |
| B1 Overview | Sees what needs a decision and the size of each collection. Exports a summary CSV. |
| B2 Events, B3 review drawer | Approves, requests changes (feedback required) or rejects submitted events. |
| B4 Attendance, B5 correction dialog | Keeps a flagged record (clears the flag) or invalidates a record with a reason. If its +3 was paid, a −3 reversal is written. |
| B6 Users | Looks up accounts, gives or changes club seats (owner, committee, scanner). |
| B7 Change log | Reads every decision with who made it and why. Undoes a club seat change. |
| B8 Clubs | Adds clubs, manages committee accounts. |
| B9 Bookings | Reads every booking and the attendance outcome it led to. |
| B10 Points ledger | Revokes a credited entry with a reason (adds a reversal; entries are never edited). |

Every write runs in one Firestore transaction together with an entry in `auditLog`. The rules make that log
admin-only, append-only, stamped with the server time and the writer's own uid.

## Run it on the emulators

Needs Node 20+ and Java 21+ (Android Studio's bundled JBR works). Three terminals, from the repository root:

```bash
cd firebase && npm ci && npm run emulators      # 1: Auth + Firestore emulators (project demo-scpd)
cd firebase && npm run seed                     # 2: demo data, every password is scpd-demo
cd console && npm ci && npm run dev             # 3: http://localhost:5173
```

Sign in as `office@scpd.example` / `scpd-demo`. Only accounts with a document in `admins/{uid}` get in.

On Windows, if the emulator's Java fails to open its socket under a user folder with a space in it, set
`JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=C:\Users\Public\scpd-jsock` first (create that folder).

## Run it against the live project

The web app "s-CPD office console" is registered on `scpd-tracker`, and its rules (with `auditLog`) are deployed.

1. Save the web app's config as `console/firebase.live.json` (gitignored). From `firebase/`:
   `npx firebase apps:sdkconfig WEB 1:505373303924:web:5cc00ef92d38000e345d21 --project scpd-tracker`, then copy
   `apiKey`, `authDomain`, `projectId` and `appId` into that file as JSON. `VITE_FIREBASE_*` variables
   (see `.env.example`) override it if set.
2. `npm run dev:live`, or `npm run build` for a static site in `dist/`.
3. Sign in with an office account: one that has a document in `admins/{uid}` on the live project.

Firebase Hosting is free on Spark. To host it, add to `firebase/firebase.json`:
```json
"hosting": {
  "public": "../console/dist",
  "ignore": ["**/.*"],
  "rewrites": [{ "source": "**", "destination": "/index.html" }],
  "headers": [{
    "source": "**",
    "headers": [
      { "key": "X-Frame-Options", "value": "DENY" },
      { "key": "X-Content-Type-Options", "value": "nosniff" },
      { "key": "Referrer-Policy", "value": "no-referrer" }
    ]
  }]
}
```
then `npm run build` here and `npx firebase deploy --only hosting --project scpd-tracker`. Ask Keiki before deploying.

Run `npm test` here to verify the console's unit tests.

## Limits (by design, not worked around)

- **No account creation or deletion.** A browser has no Admin SDK, so the console can't create or delete other
  people's Firebase Auth accounts. Creating them from a browser would need a second Firebase app instance signed in
  as each new user, which is fragile; it is left out. Students sign up in the app; the office deletes accounts in
  the Firebase console.
- **Office access** is granted by adding `admins/{uid}` in the Firebase console. The rules refuse every client write to `admins`.
- **No "last sign-in".** That is Auth metadata only the Admin SDK can read. The Users table shows when the
  student's phone was bound instead.
- **No attachments.** Cloud Storage is not part of the free plan, so the review drawer shows file names only.
- **Points are 3 per event** (`Policy.POINTS_PER_EVENT` in the app), not the larger figures in the Figma mock-up.
- **Keeping a flagged record** clears the flag. The +3 is then written by the student's app the next time it opens
  (`FirebaseAttendanceRepository.reconcileAwards`), not by the console. A rejected record can never earn it:
  the ledger rule checks `rejectReason`.
- **Record references** are Firestore document IDs (for example `debate-night_u-aisha_award`), not the short
  `EVT-0096` style numbers in the mock-up, which the data does not have.
- The app shows a rejection reason in the student's attendance history; it sends no push notification.
