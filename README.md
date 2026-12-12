**COMP3040 Mobile Device Programming - s-CPD Tracker (Group M)**

| Group member | Student ID | Part 1 responsibility | Part 2 responsibility |
|---|---|---|---|
| Moiz Israr Malik | 20705922 | Requirements and user stories: R1-R6 | _[TODO: confirm]_ My Events screens, dual-role accounts and notifications, own-club points and cancellation fixes, Room and WorkManager tests, live acceptance testing and demo screenshots |
| Tham Wing Lok | 20611657 | Technical design and diagrams | _[TODO: confirm]_ Settings screen, Under review and Awaiting sync states, as-built architecture and sync diagrams |
| Wong Cheuk Kei | 20602511 | UI/UX design and wireframes | Student and committee screens, Firebase backend and security rules, release build, final UI polish, documentation |

| Deliverable | Link |
|---|---|
| Source code | This repository, branch `main` |
| Signed APK | _[TODO: link to `app-release.apk` in the GitHub release]_ |
| Demonstration video (10 min) | _[TODO: link]_ |
| Report (about 3000 words) | This page and the pages it links to |


## 1. Overview

s-CPD is a native Android app, written in Kotlin with Jetpack Compose, for University of Nottingham Malaysia students and club committees. Students find and book approved events, check in with a rotating QR code, and see the points they have earned. Committees create events, submit them for approval and run check-in. The s-CPD office approves events and corrects attendance in the backend, as the brief allows. All three actors share one Firebase backend.

The report follows the structure in the coursework brief: [delivered scope](#3-delivered-scope), [technical design](#4-technical-design-and-implementation), [challenges and solutions](#5-challenges-and-solutions) and [testing and validation](#6-testing-and-validation). Longer pages are linked from each section.


## 2. Build and run

1. Open the project in Android Studio (a version that supports AGP 9.4 and compile SDK 37) and let Gradle sync.
2. Create an emulator that matches the marking device: **Pixel 2 (1080 × 1920, 420 dpi), Android 12 (API 31) or newer**.
3. Run the `app` configuration. This debug build uses the in-memory backend, so it works without any setup. Its data resets when the app is closed.

The build to mark is the signed APK from the table above. Drag it onto the running emulator, or run `adb install app-release.apk`. It always talks to our Firebase project `scpd-tracker`, so it needs an internet connection the first time you sign in. Building the Firebase version from source needs the project values described below; without them, building from source gives the in-memory app.

From a terminal: `./gradlew assembleDebug` builds the app, `./gradlew testDebugUnitTest` runs the unit tests, and `./gradlew connectedDebugAndroidTest` runs the instrumented tests on a running emulator. On this default build, `FirebaseBackendSmokeTest` and `PermissionRevokedTest` are skipped; they run when the build is made with `-Pscpd.backend=firebase` and the Firebase emulators are running.

### Which backend a build uses

| Build | Backend |
|---|---|
| `./gradlew installDebug` | In-memory backend (all automated tests use it) |
| `./gradlew installDebug -Pscpd.backend=firebase` | Local Firebase emulators, project `demo-scpd` |
| `./gradlew installDebug -Pscpd.firebase.target=live` | The real Firebase project `scpd-tracker` |
| `./gradlew assembleRelease` | Always `scpd-tracker`, never the emulators |

The Firebase project values and the release keystore come from `~/.gradle/gradle.properties`, never from the repository. Setting up Firebase, deploying the rules and loading the demo data are described in [`firebase/README.md`](firebase/README.md).

### Demo accounts

Every account uses the password `scpd-demo`.

| Email | Role | What it shows |
|---|---|---|
| `student1@scpd.example` | Student | Aisha. Booked on the live Leadership Workshop, with 3 weeks of history and one reversed award |
| `student2@scpd.example` | Student | Daniel. Has not chosen interests yet, so the first-run Interests screen appears |
| `committee.tech@scpd.example` | Club Committee | Computer Science Society owner. Runs the live workshop |
| `committee2.tech@scpd.example` | Club Committee | A second personal account for the same club (no shared club login) |
| `scanner.tech@scpd.example` | Club Committee | Firebase only. Can run check-in, but the rules refuse creating, editing or cancelling events |
| `committee.arts@scpd.example` | Club Committee | Arts Club. Can't see CS Society drafts or attendees |
| `office@scpd.example` | s-CPD office | Firebase only. No Android screens: works in the office web console ([`console/`](console/README.md)) |

Event dates are generated relative to the moment the data is loaded, so there is an event happening now, a full event and a clashing pair. The in-memory build loads its data each time the app starts. On `scpd-tracker` the Leadership Workshop is loaded with check-in already open. Check-in stays open until a committee account taps **End check-in**, even after the workshop's 2-hour slot has passed, so check-in can be tested on any date. Each student checks in once per event: `student1`, `student2` and `c14@scpd.example` to `c19@scpd.example` are booked and have not checked in yet. **End check-in** can't be undone in the app, so leave check-in open for the next tester. Reloading the demo data resets the workshop and unlinks the demo accounts from any phone they were used on. _[TODO: reload the live demo data before the video and on 14 December, then update this line with the time.]_

### Acting as the s-CPD office

On Firebase, the office uses the office web console in [`console/`](console/README.md), a desktop web app on the same Firebase project. It approves, rejects or requests changes to events, keeps or invalidates flagged attendance, reverses awards, manages clubs and committee seats, and records every decision in an admin-only change log. Creating or deleting accounts and granting office access still happen in the Firebase console. Debug builds also have a **Developer menu** (Profile or Account → Developer menu) that can approve, reject or request changes to events, reverse the latest award, simulate being offline and move the clock forward one hour.

### Demo walkthrough (signed APK)

The emulator has no camera to point at another phone, so this uses two emulators and the 6-digit backup code.

1. On the first emulator, sign in as `committee.tech`, open **Check-in → Leadership Workshop**, and leave the live QR and its backup code on screen.
2. On the second emulator, sign in as `student1`, tap **Check in** on Home, and type the backup code into **Backup code**. Codes change every 30 seconds, so type the one on screen now.
3. As the committee, tap **Open checkpoint**. As the student, enter the checkpoint code. Both stages are verified and 3 points are added on Progress.

An account is linked to the first phone it signs in on. Moving it to another phone is allowed once every 24 hours; inside that time it still signs in, but its check-ins are saved as **Under review**. Backup codes need a connection, so an offline check-in in the signed APK needs a real QR scan. The debug walkthrough below shows the offline path on one emulator.

### Demo walkthrough (in-memory debug build)

1. Sign in as `committee.tech`, open **Check-in → Leadership Workshop**, and leave the live QR on screen.
2. Sign out and sign in as `student1`. Tap **Check in** on Home and use **Debug: read the organiser's live QR** (the emulator has no camera to point at another phone), or type the 6-digit backup code.
3. Turn on **Simulate offline** in the Developer menu and scan again. The stage shows **Saved on phone**. Turn it off and the scan uploads and verifies by itself.
4. As the committee, tap **Open checkpoint**. As the student, scan the checkpoint. Both stages are verified and 3 points are added.
5. In the Developer menu, reverse the award. Progress shows the -3 line with the office's reason.


## 3. Delivered scope

| Requirement | What the app delivers | Evidence |
|---|---|---|
| **R1** Approval workflow | Committees draft events and submit them for approval. The office approves, rejects or requests changes. An approved event is locked: the club can't edit it, only cancel it. | User stories R1 in [Section 7](docs/part2/7-user-stories-v2.md#r1--event-review) |
| **R2** Marketplace and booking | Home and Explore show approved events with search, interest filters and recommendations. A full event offers a waitlist, and the first student on it gets a cancelled place. A clashing booking is refused, and a student can hold at most 5 active bookings. | [Section 7, R2](docs/part2/7-user-stories-v2.md#r2--marketplace-and-booking) |
| **R3** Secure and reliable attendance | Signed QR and backup codes rotate every 30 seconds and are checked against the server's clock. Events can require a second checkpoint scan. One account is bound to one phone (moving to another phone waits 24 hours), and a second account on the same phone is held for review. Backup codes allow 5 tries. | [Threat model](docs/part2/8-threat-model.md) |
| **R4** Online and offline | A scan without a connection is saved in Room and shows **Saved on phone**. WorkManager uploads it when the phone is back online, even if the app was closed. The server accepts it only within 2 hours of check-in closing. The committee phone keeps showing valid codes offline. The queue is kept on disk in the Firebase build; the in-memory debug build keeps it in memory. | [Offline](docs/part2/10-free-tier-backend.md#offline) |
| **R5** Points and progress | 3 points are credited once both stages are verified. Points for a flagged record are held until the office clears it. A reversal keeps the history and shows the office's reason. Members earn no points at their own club's events. | [Section 7, R5](docs/part2/7-user-stories-v2.md#r5--points-and-progress) |
| **R6** Roles and access | Firebase Authentication with email and password. Firestore security rules decide what each role can read and write. Each club has personal committee accounts with the role owner, committee or scanner. | [Section 10](docs/part2/10-free-tier-backend.md) |
| **Own feature 1** Personalised recommendations | Students choose interests. Home ranks events by those interests and by the student's verified attendance, and says why each one is suggested. | [Section 2](docs/2-requirements-analysis.md#original-features) |
| **Own feature 2** Weekly attendance streak | Progress counts consecutive weeks with verified attendance, and recalculates when an award is reversed. | [Section 2](docs/2-requirements-analysis.md#original-features) |

**Not delivered, and known limits.** The 5-booking limit, the clash check and the no-show pause run on the phone only, because Firestore rules can't run a query. The Create event form lets a club attach a poster and a venue approval file, but the Firebase build doesn't upload them, because Cloud Storage needs a paid plan: published events use built-in poster art. Booking reminders are scheduled on the phone and fire when the app is closed, but alerts about changes made elsewhere (an event cancelled, the checkpoint opening, a waitlist place) appear only while the app is running or when it is next opened, because the free plan has no Cloud Functions to send push messages. Backup codes need a connection, so an offline check-in needs a QR scan.


## 4. Technical design and implementation

**Architecture.** The app uses MVVM with repositories. Each screen has a ViewModel that exposes one `StateFlow` of screen state, and the Compose screen only draws that state and sends user actions back. ViewModels call repository interfaces (`data/Repositories.kt`), never Firebase directly. `AppContainer` builds every repository in one place and chooses the backend: the in-memory backend for tests, or the Firebase repositories. Business rules such as booking limits, streaks and recommendations are plain Kotlin classes in `domain/`, so they are unit-tested without Android.

**Backend.** Firebase Authentication and Cloud Firestore on the free Spark plan. Because Spark has no Cloud Functions, the server-side checks are written as Firestore security rules, which run on Google's servers and can't be skipped by a modified app. [Section 10](docs/part2/10-free-tier-backend.md) shows where each check from the Part 1 design now lives.

**Offline.** Scans are written to a Room table first and uploaded by a WorkManager job with a network constraint and exponential backoff. Each scan has a client-generated request ID, so an upload that is retried can't be counted twice. A saved scan leaves the phone only once the server has accepted or refused it; if the server is only busy or over its free quota, the scan stays queued. In the Firebase build, the session and the queue are both stored on disk, so they survive Android killing the app when a permission is turned off in Settings. The in-memory debug build keeps them in memory, so it starts fresh after the app is killed.

**Design patterns and why.**

| Pattern | Where | Advantage for this app |
|---|---|---|
| MVVM with unidirectional state | Every screen | Screen state survives rotation, and ViewModels are tested without a device |
| Repository interfaces | `data/` | The same screens run on the in-memory or the Firebase backend, so the UI tests need no network |
| Outbox (local queue, then upload) | `data/local/` | A check-in is never lost when the network drops or the app is killed |
| Manual dependency injection | `di/AppContainer` | One place to swap implementations, without the build cost of a DI framework |

**Diagrams.** [Architecture as built](docs/part2/6-changes-since-part1.md#architecture-as-built) · [Check-in and offline sync as built](docs/part2/6-changes-since-part1.md#check-in-and-offline-sync-as-built) · [Status terms and data model](docs/4-3-status-and-data-model.md) · [Screen flows](docs/4-2-screen-flows.md)

**Project structure.**

```
app/src/main/java/com/example/scpd_tracker/
  model/        Plain data: events, bookings, attendance, points, users
  domain/       Pure Kotlin rules: Policy, BookingRules, StreakCalculator, RecommendationRanker, EventFormValidator
  data/         Repository interfaces, the in-memory backend (fake/), the Firebase backend (firebase/),
                the Room scan queue and upload job (local/) and device sources (system/)
  di/           AppContainer: builds every repository in one place and picks the backend
  ui/           One package per feature, each with its screen and ViewModel; navigation/ chooses the graph by role
firebase/       Firestore security rules, rules tests and the demo seed script
console/        Office web console (Vite and the Firebase JS SDK) for event review, attendance corrections and the change log
docs/           Part 1 proposal (Sections 2-5) and Part 2 pages (Sections 6-10)
```


## 5. Challenges and solutions

| Challenge | What we did | Where it is explained |
|---|---|---|
| No budget for Cloud Functions, which Part 1 relied on for every server check | Moved each check into Firestore security rules, using the server clock, `get()` and `getAfter()`, and tested every rule on the emulator | [Section 10](docs/part2/10-free-tier-backend.md) |
| Stopping a student checking in for a friend | Rotating signed codes, a second checkpoint scan, one phone per account, and the screen lock before a check-in. A friend at the event holding the real, unlocked phone can still cheat. | [Section 8](docs/part2/8-threat-model.md) |
| A permission turned off in Settings kills the app, which lost in-memory scans and the session | Stored the session and the scan queue on disk, then proved it with a recorded revoke test | [Evidence](docs/part2/evidence-permission-revoked.txt) |
| The markers' emulator can't reach a laptop running the Firebase emulators | A real Firebase project for the release build, with the project values kept outside the repository | [Section 10](docs/part2/10-free-tier-backend.md#deployment-and-builds) |
| Several committee members sharing one club login | Personal accounts with a role per club, checked by the rules | [Section 10](docs/part2/10-free-tier-backend.md) |
| Requirements review findings from SQA | Each finding answered and fixed | [Section 9](docs/part2/9-sqa-review-response.md) |
| Our own code and rules review found holes: the phone-switch cooldown could be skipped by backdating it, a club could create a draft with check-in already marked open, and the committee QR screen read the server every second, which would use up the free plan's daily reads | Closed both gaps in the rules with new tests. QR codes are now made from the phone's live copy of the event, so the screen costs no reads per tick | `firebase/test/rules.test.mjs` |
| A saved scan could be lost in rare cases: a timed-out upload looked saved before the server answered, and a busy or over-quota server was treated as a refusal | The phone waits for the server's answer before it deletes a saved scan, and keeps the scan when the server is only busy | [Offline](#4-technical-design-and-implementation) |
| The seeded live workshop expired after 2 hours, so check-in stopped working for markers on later dates | Kept check-in live until the committee taps **End check-in**, and added unit and rules tests (`EventEndTest`, `rules.test.mjs`) | [Demo accounts](#demo-accounts) |
| On the shorter Pixel 2 (`731 dp`), the entry screen dropped the hero copy and clamped Gilbert to `56 dp` inside a fixed-height `Box`, unlike on Pixel 7a | Removed the `760 dp` portrait cutoff so Pixel 2 and Pixel 7a share the same scrollable entry hero and full `88 dp` Gilbert, verified on both emulators | `ui/auth/AuthScreens.kt` |
| Emulator camera preview went black after switching student accounts during shared-device testing, and a notification UI test occasionally raced the system shade | Logged the emulator camera issue ([issue #3](https://github.com/k31k1w0n9/Group-M-sCPD-Tracker/issues/3)) while `FirebaseBackendSmokeTest` and rules tests verify shared-device flagging; updated the notification test to wait for the posted notification | [Acceptance testing](docs/part2/acceptance-testing.md) |


## 6. Testing and validation

**Strategy.** Most logic is tested on the JVM, where tests are fast and repeatable. Screens and whole journeys are tested on the Pixel 2 emulator, and the security rules are tested on the Firestore emulator.

| Kind | Where | What it covers |
|---|---|---|
| Domain (JUnit) | `app/src/test/.../domain` | Booking rules, streak weeks, recommendation ranking, event form validation and attendance outcomes |
| Data (coroutines-test) | `app/src/test/.../data/fake` | Booking transaction and waitlist, offline queue and sync, signed codes, rate limiting and device flags |
| Offline queue (Robolectric) | `app/src/test/.../data/local` | The Room scan queue (duplicate scans, order, clearing on sign-out) and the WorkManager job that uploads a saved scan after reconnecting |
| ViewModel (coroutines-test) | `app/src/test/.../ui` | Every screen's state, including offline, double taps and state that survives recreation |
| Theme (JUnit) | `app/src/test/...` | WCAG AA contrast for every text and status colour pair |
| Compose UI and end to end (instrumented) | `app/src/androidTest` | Screens at the Pixel 2 size (411 × 731 dp), sign-in for both roles, and rotation |
| Permission revoked (instrumented) | `PermissionRevokedTest.kt` | The camera turned off in Settings on the Firebase build: the app restarts signed in with saved scans kept |
| Firebase end to end (instrumented) | `FirebaseBackendSmokeTest.kt` | The real app code against Firebase: booking, live and offline check-in, the +3 award, a second account on one phone |
| Security rules (Node) | `firebase/test` | Every Firestore rule, run with `npm test` in `firebase/` |
| Office console (Node) | `console/test` | Status and booking outcomes, CSV export escaping and change log undo rules, run with `npm test` in `console/` |

**Results.** Each row gives the date of its last run. _[TODO: re-run on the final `main` build and update the dates.]_

| Check | Last run | Result |
|---|---|---|
| Unit tests (`./gradlew testDebugUnitTest`) | 10 December | 197 / 197 pass |
| Security rules (`npm test`) | 10 December | 58 / 58 pass |
| Office console (`npm test` in `console/`) | 12 December | 8 / 8 pass |
| Firebase end to end, Pixel 7a, against the local emulators | 6 December | Pass |
| Firebase end to end, Pixel 2 API 31, against `scpd-tracker` | 3 December | Pass |
| Permission revoked while the app is closed | 26 November | Pass on Pixel 2 and Pixel 7a ([log](docs/part2/evidence-permission-revoked.txt)) |
| Signed release APK on Pixel 2 API 31 | 3 December (rebuilt APK launch verified 10 December) | Signs in and shows the student's points |
| Instrumented tests (`./gradlew connectedDebugAndroidTest`, 34 tests on Pixel 2 API 31 and Pixel 7a; the two Firebase classes skip on the default build) | 10 December | 31 / 31 pass, 3 skipped |

**Difficult conditions.** No network: the offline queue tests and the Firebase offline check-in. Rotation: the end-to-end rotation test and the ViewModel recreation tests. Invalid input: `EventFormValidatorTest`, the backup-code format check and the rules tests for altered or expired codes.

**Validation with users.** _[TODO: who tried the app (for example 5 students and 2 committee members), the tasks they did, what they said, and what we changed because of it.]_ The SQA team's requirements review and our response are in [Section 9](docs/part2/9-sqa-review-response.md).


## 7. Documentation

| Section | Page | What it covers |
|:---:|---|---|
| **2** | [Requirements analysis](docs/2-requirements-analysis.md) | Part 1 requirements, user stories, role permissions and original features |
| **3** | [Challenges, risks and assumptions](docs/3-challenges-risks-assumptions.md) | Part 1 risks and the assumptions behind the design |
| **4** | [Architecture](docs/4-1-architecture.md) · [Screen flows](docs/4-2-screen-flows.md) · [Status terms and data model](docs/4-3-status-and-data-model.md) · [Attendance security and offline sync](docs/4-4-attendance-security-and-sync.md) | Part 1 technical design |
| **5** | [Student wireframes](docs/5-1-student-wireframes.md) · [Committee wireframes](docs/5-2-committee-wireframes.md) · [Figma Refined v3](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=368-2) | App screenshots for every student and committee journey, linked to their Figma Refined v3 frames |
| **6** | [Changes since Part 1](docs/part2/6-changes-since-part1.md) | Design, security and code changes while building, and why |
| **7** | [User stories v2](docs/part2/7-user-stories-v2.md) | Re-ranked stories, new stories and abuse stories, each linked to its test |
| **8** | [Threat model](docs/part2/8-threat-model.md) | Twelve ways to cheat, the defence for each, its test and what remains weak |
| **9** | [SQA review response](docs/part2/9-sqa-review-response.md) | Each finding from SQA Group 13's requirements review and how we fixed it |
| **10** | [Backend on the free Firebase plan](docs/part2/10-free-tier-backend.md) | Where each server check lives, deployment, and testing evidence |


## 8. Credits and licences

- [Inter](https://rsms.me/inter/) typeface: SIL Open Font License 1.1 (`app/src/main/assets/licenses/inter-ofl.txt`).
- [ZXing](https://github.com/zxing/zxing) for drawing QR codes: Apache License 2.0.
- [CameraX](https://developer.android.com/jetpack/androidx/releases/camera), Jetpack Compose, Navigation, Lifecycle, DataStore, Biometric, Room and WorkManager: Apache License 2.0.
- [Firebase Android SDK](https://github.com/firebase/firebase-android-sdk) (Authentication and Cloud Firestore): Apache License 2.0.
- [Firebase JavaScript SDK](https://github.com/firebase/firebase-js-sdk) for the office console: Apache License 2.0.
- [Vite](https://vite.dev/) to build the office console: MIT License.
- [ML Kit Barcode Scanning](https://developers.google.com/ml-kit/vision/barcode-scanning): ML Kit Terms of Service.
- [Kotlin coroutines](https://github.com/Kotlin/kotlinx.coroutines) and [Turbine](https://github.com/cashapp/turbine): Apache License 2.0.
- [JUnit 4](https://junit.org/junit4/): Eclipse Public License 1.0.
- [Robolectric](https://robolectric.org/) for the offline queue tests: MIT License.
- [Firebase CLI](https://github.com/firebase/firebase-tools) (MIT License) and [`@firebase/rules-unit-testing`](https://www.npmjs.com/package/@firebase/rules-unit-testing) (Apache License 2.0) for the rules tests and the seed script.
- Material Symbols icons: Apache License 2.0.
- University of Nottingham logo (`university_logo.png`): a trademark of the University of Nottingham, used unaltered for this university coursework, following the [university's logo guidelines](https://www.nottingham.ac.uk/brand/visual/logos.aspx).
- Gilbert, the app's mascot (`gilbert*.png`, `interest_*.jpg` and the launcher icon `ic_launcher*.png`): generated by our team with ChatGPT ([prompt and output](https://chatgpt.com/share/6b15ad32-7b04-83ec-a980-45f77c3e2c9d)). The miniature hoodie badges (`interest_logo_*.png`) reuse the University of Nottingham logo under the same coursework trademark guideline.
- Event card poster photos (`poster_featured_photo.jpg`, `poster_ai_photo.jpg`): generated by our team with Google Gemini for the demo events.
- Campus header photos (`campus.jpg`, `home_campus.jpg`, `committee_campus.jpg`): photograph of the University of Nottingham Malaysia Trent Building, used for this university coursework _[TODO: add source URL if downloaded from nottingham.edu.my]_.
