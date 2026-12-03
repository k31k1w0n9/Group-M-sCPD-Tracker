**COMP3040 Mobile Device Programming — s-CPD Tracker (Group M)**

| Group member | Student ID | Main responsibility |
|---|---|---|
| Moiz Israr Malik | 20705922 | Requirements and user stories: R1–R6 |
| Tham Wing Lok | 20611657 | Technical design and diagrams |
| Wong Cheuk Kei | 20602511 | UI/UX design and wireframes |


## 1. Project overview

s-CPD is a native Android app for University of Nottingham Malaysia students and club committees. Students discover and book events, check in with a rotating QR code, and track verified attendance. Events that need a later checkpoint show the two-scan requirement before booking. Committees submit events and run check-in. The s-CPD office reviews submissions and corrects attendance in the backend. The app adds two original features: personalised event recommendations and weekly attendance streaks.

The documentation is split into short pages so each one can be read on its own. Sections 2 to 5 are the Part 1 proposal. Sections 6 to 9 record what changed while we built the app, including our response to the SQA requirements review.

| Section | Page | What it covers |
|:---:|---|---|
| **2** | [Requirements analysis](docs/2-requirements-analysis.md) | Functional and non-functional requirements, user stories, role permissions and original features |
| **3** | [Challenges, risks, and assumptions](docs/3-challenges-risks-assumptions.md) | Attendance, booking and access risks, and the assumptions behind the design |
| **4** | [Architecture](docs/4-1-architecture.md) | MVVM app structure, Firebase backend, roles and sign-in |
| | [Screen flows](docs/4-2-screen-flows.md) | Student and Committee navigation |
| | [Status terms and data model](docs/4-3-status-and-data-model.md) | Status definitions, lifecycles and the entity-relationship diagram |
| | [Attendance security and offline sync](docs/4-4-attendance-security-and-sync.md) | Arrival and checkpoint verification, saved QR scans and attendance outcomes |
| **5** | [Student wireframes](docs/5-1-student-wireframes.md) | Entry, discovery, booking, My Events, check-in, progress and profile |
| | [Committee wireframes](docs/5-2-committee-wireframes.md) | Entry, dashboard, submissions, events, check-in, attendance and account |
| | [UI rule book](docs/ui-rules.md) | The Refined v3 rules every app screen is checked against: words, buttons, headers, footers, sheets and cards |
| **6** | [Changes since Part 1](docs/part2/6-changes-since-part1.md) | Design, security and code changes made while building the app, and why |
| **7** | [User stories v2](docs/part2/7-user-stories-v2.md) | Re-ranked stories, new stories and abuse stories, each linked to its test |
| **8** | [Threat model](docs/part2/8-threat-model.md) | Twelve ways to cheat, the defence for each, its test and what remains weak |
| **9** | [SQA review response](docs/part2/9-sqa-review-response.md) | Each finding from SQA Group 13's requirements review and how we fixed it |
| **10** | [Backend on the free Firebase plan](docs/part2/10-free-tier-backend.md) | Where each server check lives without Cloud Functions, deployment, and testing evidence |


## 2. Requirements analysis

The app meets six requirements: event review (R1), discovery and booking (R2), check-in (R3), offline use (R4), points and progress (R5) and access (R6). Twenty-two user stories cover all three actors, including full events, attendance without a connection and attempts to cheat. [Read Section 2](docs/2-requirements-analysis.md).


## 3. Challenges, risks, and assumptions

The main risks are proxy check-in, relayed codes, late or altered offline scans, overbooking and cross-club access. Each risk has a response and the limitation that remains. [Read Section 3](docs/3-challenges-risks-assumptions.md).


## 4. Technical design

The Kotlin app uses MVVM with repositories, Room for offline data and Firebase for shared data and trusted operations. Section 4 is split into four pages: [architecture](docs/4-1-architecture.md), [screen flows](docs/4-2-screen-flows.md), [status terms and data model](docs/4-3-status-and-data-model.md), and [attendance security and offline sync](docs/4-4-attendance-security-and-sync.md).


## 5. UI design and wireframes

The Part 1 wireframes show the main journeys and example states. The Part 2 frontend follows Refined v3 on every screen for both roles, and keeps the Refined v2 campus hero on each tab, which collapses to a navy bar when you scroll. The [UI rule book](docs/ui-rules.md) lists the rules each screen is checked against on the Pixel 2 emulator. The Part 2 changes and SQA response explain the app's behaviour. [Student proposal wireframes](docs/5-1-student-wireframes.md) · [Committee proposal wireframes](docs/5-2-committee-wireframes.md) · [Refined v2](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=325-2998) · [Refined v3](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=368-2)


## 6–10. Part 2 changes

The app is complete for both roles and runs on Firebase (project `scpd-tracker`). Firestore security rules do the server-side checks, because the free Spark plan has no Cloud Functions. Debug builds and all automated tests still use an in-memory backend behind the same repository interfaces. Each person has one account. A club can have several committee accounts, each with its own role (owner, committee or scanner), and a committee member can sign in to the student side with the same email. Check-ins made offline are saved in Room and uploaded by WorkManager, even after the app is closed or a permission is turned off in Settings. [Changes since Part 1](docs/part2/6-changes-since-part1.md) · [User stories v2](docs/part2/7-user-stories-v2.md) · [Threat model](docs/part2/8-threat-model.md) · [SQA review response](docs/part2/9-sqa-review-response.md) · [Backend on the free Firebase plan](docs/part2/10-free-tier-backend.md).


## Build and run

1. Open the project in Android Studio (a version that supports AGP 9.4 and compile SDK 37) and let Gradle sync. Gradle downloads the JDK it needs automatically.
2. Create an emulator matching the marking device: **Pixel 2, Android 12 (API 31) or newer**.
3. Run the `app` configuration.

From a terminal: `./gradlew assembleDebug` builds the app, `./gradlew testDebugUnitTest` runs the unit tests, and `./gradlew connectedDebugAndroidTest` runs the instrumented tests on a running emulator.

### Which backend a build uses

| Build | Backend |
|---|---|
| `./gradlew installDebug` | In-memory demo backend (all automated tests use this) |
| `./gradlew installDebug -Pscpd.backend=firebase` | Local Firebase emulators, project `demo-scpd` |
| `./gradlew installDebug -Pscpd.firebase.target=live` | The real Firebase project `scpd-tracker` |
| `./gradlew assembleRelease` | Always the real `scpd-tracker` project, never the emulators |

The signed release APK is the build for the markers. The Firebase project IDs and the release keystore come from `~/.gradle/gradle.properties` (`scpd.firebase.live.*` and `scpd.release.*`), never from the repo. Without the Firebase values a release build stops with an error. Without the keystore values the APK is unsigned. Setup, deploying the rules and loading the demo data are in [`firebase/README.md`](firebase/README.md).

### Demo accounts

Every account uses the password `scpd-demo`.

| Email | Role | Notes |
|---|---|---|
| `student1@scpd.example` | Student | Aisha. Booked on today's live Leadership Workshop, with 3 weeks of history and one reversed award. |
| `student2@scpd.example` | Student | Daniel. Has not chosen interests yet, so the first-run Interests screen appears. |
| `committee.tech@scpd.example` | Club Committee | Computer Science Society owner. Runs the live workshop. |
| `committee2.tech@scpd.example` | Club Committee | A second personal account for the same club (no shared club login). |
| `scanner.tech@scpd.example` | Club Committee | Firebase only. CS Society scanner: can run check-in, but the rules refuse creating, editing or cancelling events. |
| `committee.arts@scpd.example` | Club Committee | Arts Club. Can't see CS Society drafts or attendees. |
| `office@scpd.example` | s-CPD office | Firebase only. No Android screens: works in the Firebase console. |

Event dates are generated relative to today, so there is always an event happening now, a full event and a clashing pair. The in-memory data resets when the app process ends. On Firebase the data stays until the seed script is run again.

### Acting as the s-CPD office

The brief lets the admin work in the backend only. On Firebase, the office approves events, clears flags and reverses awards in the Firebase console (or the Emulator UI at http://localhost:4000 when running locally). Debug builds also have a **Developer menu** (Profile or Account → Developer menu). It can:

- approve, reject or request changes to submitted events
- reverse the latest award for the signed-in student
- simulate being offline
- move the clock forward one hour, to show deadlines

### Demo walkthrough

This uses the in-memory debug build, which has the debug QR reader and the developer menu.

1. Sign in as `committee.tech`, open **Check-in → Leadership Workshop**, and leave the live QR on screen.
2. Sign out, then sign in as `student1`. Tap **Check in** on Home and use **Debug: read the organiser's live QR** (the emulator has no camera to point at another phone), or type the 6-digit backup code.
3. Turn on **Simulate offline** in the developer menu and scan again. The stage shows **Saved on phone**. Turn it off and the scan uploads and verifies by itself.
4. As the committee, tap **Open checkpoint**. As the student, scan the checkpoint. Both stages are verified and 3 points are added.
5. In the developer menu, reverse the award. Progress shows the −3 line with the office's reason.


## Tests

| Kind | Where | What it covers |
|---|---|---|
| Domain (JUnit) | `app/src/test/.../domain` | Booking rules, streak weeks, recommendation ranking, event form validation and attendance outcomes |
| Data (coroutines-test) | `app/src/test/.../data/fake` | Booking transaction and waitlist, offline queue and sync, signed codes, rate limiting and device flags |
| Offline queue (Robolectric) | `app/src/test/.../data/local` | The Room scan queue (duplicate scans, order, clearing on sign-out) and the WorkManager job that uploads a saved scan after reconnecting |
| QR codes (JUnit) | `app/src/test/.../data/firebase` | QR and backup-code signing, matching the rules' maths |
| ViewModel (coroutines-test) | `app/src/test/.../ui` | Every screen's state, including offline, double taps and state that survives recreation |
| Theme (JUnit) | `app/src/test/...` | WCAG AA contrast for every text and status colour pair |
| Compose UI and end-to-end (instrumented) | `app/src/androidTest` | Screens at the Pixel 2 size (411 × 731 dp), sign-in for both roles, and rotation |
| Permission revoked (instrumented) | `app/src/androidTest/.../PermissionRevokedTest.kt` | The camera turned off in Settings: the app restarts signed in with saved scans kept. Recorded run: [evidence](docs/part2/evidence-permission-revoked.txt) |
| Firebase end to end (instrumented) | `app/src/androidTest/.../FirebaseBackendSmokeTest.kt` | The real app code against the Firebase emulators: booking, live and offline check-in, the +3 award, a second account on one phone |
| Security rules (Node) | `firebase/test` | Every Firestore rule, run with `npm test` in `firebase/` |


## Project structure

```
app/src/main/java/com/example/scpd_tracker/
  model/        Plain data: events, bookings, attendance, points, users
  domain/       Pure Kotlin rules: Policy, BookingRules, StreakCalculator, RecommendationRanker, EventFormValidator
  data/         Repository interfaces, the in-memory backend (fake/), the Firebase backend (firebase/),
                the Room scan queue and upload job (local/) and device sources (system/)
  di/           AppContainer: builds every repository in one place and picks the backend
  ui/           One package per feature, each with its screen and ViewModel; navigation/ chooses the graph by role
firebase/       Firestore security rules, rules tests and the demo seed script
docs/           Sections 2 to 10 and the UI rule book
```


## Credits and licences

- [Inter](https://rsms.me/inter/) typeface: SIL Open Font License 1.1 (`app/src/main/assets/licenses/inter-ofl.txt`).
- [ZXing](https://github.com/zxing/zxing) for drawing QR codes: Apache License 2.0.
- [CameraX](https://developer.android.com/jetpack/androidx/releases/camera), Jetpack Compose, Navigation, Lifecycle, DataStore, Biometric, Room and WorkManager: Apache License 2.0.
- [Firebase Android SDK](https://github.com/firebase/firebase-android-sdk) (Authentication and Cloud Firestore): Apache License 2.0.
- [Robolectric](https://robolectric.org/) for the offline queue tests: MIT License.
- [ML Kit Barcode Scanning](https://developers.google.com/ml-kit/vision/barcode-scanning): ML Kit Terms of Service.
- Material Symbols icons: Apache License 2.0.
