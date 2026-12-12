[s-CPD overview](../../README.md) › **6. Changes since Part 1**

## 6. Changes since Part 1

Part 1 is unchanged in sections 2 to 5. This page lists what we changed while building the app, and why. Our answers to the Part 1 feedback from the lecturer and TA are at the top of [7. User stories v2](7-user-stories-v2.md#response-to-the-part-1-feedback). The user stories that come out of these changes are in [7. User stories v2](7-user-stories-v2.md), and the attacks they answer are in [8. Threat model](8-threat-model.md). The requirements review from our SQA team, and what we changed for each finding, is in [9. SQA review response](9-sqa-review-response.md).

### What the app runs on

The app supports two backends behind the same repository interfaces in `data/Repositories.kt`: the Firebase Spark backend (Firebase Auth, Cloud Firestore, Firestore security rules, Room scan queue and WorkManager) used by the signed release APK, and an in-memory backend (`data/fake/FakeBackend.kt`) used by default debug builds and automated UI/unit tests.

In the Firebase build, the auth session and the Room `pending_scans` queue are stored on disk, so saved offline scans survive app restarts and permission revocations (see [10. Backend on the free Firebase plan](10-free-tier-backend.md)). The in-memory debug build keeps data in memory and resets when the app closes.

### Design changes

| Area | Part 1 | Now | Why |
|---|---|---|---|
| Tab headers | Expanded campus headers with a compact scroll state | Student and Club Committee tabs share the Refined v2 campus header. It collapses into a navy title bar on scroll. Home and Explore keep search visible. Secondary screens and short viewports use compact bars. | Keeps the roles visually consistent and frees space for content while scrolling. |
| Profile and Settings | Profile with a live check-in card and a separate Privacy & settings screen | Profile shows the account, weekly streak and a shortcut when a booked event has a scan available. Settings links to Notifications, where reminder preferences are saved, and explains how offline check-ins work. | The check-in shortcut uses the same stage as the scanner. Students change reminders in one place. |
| Committee navigation | Separate Dashboard, Events, Scan and Submissions destinations | Events groups submissions and scheduled events. Check-in and Account have their own tabs. | Matches the three destinations in the Refined v3 redesign. |
| Event day | Check-in reached from My Events only | A **Happening now** card on Home opens check-in in one tap | Checking in is the most important task on the day, so it should not be hidden. |
| Check-in screen | Separate prototype screen with its own two-tab bar and demo buttons | Themed screen inside the student navigation, with simulation controls only in a debug-build menu | It looked like a different app, and demo controls should never reach a release build. |
| Event details | Facts and a Book button | Adds the description, a "Needs 1 scan" or "Needs 2 scans" card, the cancellation rule and the organiser's contact. The bottom navigation is hidden on this screen. | Part 1 said students see the attendance requirement before booking. The screen now does that. |
| Full events | "Check again later" | **Join waitlist**. The first student in the queue is booked automatically when a place opens. | It answers the brief's question about full events properly. |
| Booking limits | None | At most 5 active bookings, cancellation closes 2 hours before the start, and booking pauses after 3 no-shows in a semester | Without limits, one student could book every event and block places for others. |
| Points request | Every event earned a fixed 3 points | The club switches on **Request s-CPD points** and gives a reason. The office grants points by approving the event. | The brief says the club *requests* points, so the request is now visible. |
| Approved events | Locked | Still locked. The committee can only cancel with a reason, which booked students see. | This matches the brief's answer ("Can a club change an event after approval? NO") with a clear way forward. |
| Recommendations | Filter by interest tags, with an optional "similar students" ranking | A ranked list with a reason on each card, for example "Because you like Tech". Clashing and already-booked events are left out. The "similar students" idea (US-21) is dropped. | A plain filter is hard to call a real feature, and we would not have the data the similar-students idea needs. |
| Streak | Breaks in any week without verified attendance | Weeks with no approved events at all, such as exam weeks, are skipped | Students should not lose a streak because no events ran. |
| Stamps and milestones | Stamps on Progress | Kept, together with a points ring to the next milestone and the full points history, including reversals | Points come from the ledger, so a reversal by the office shows as its own line with the reason. |
| Sign-out | Not covered | Signing out with scans still on the phone shows a warning first | Saved scans belong to the account and are removed on sign-out, so they would never earn points. |

### Security changes

These are summarised here. The full table is in [8. Threat model](8-threat-model.md).

- **Device ID.** Each install has a random ID that is sent with every check-in. A second account checking in with the same phone at the same event is refused and flagged for the office.
- **Identity confirmation.** Before a check-in is sent, the phone asks for the fingerprint or screen lock. If the phone has no screen lock, the check-in still goes through and the student is told to set one.
- **Offline upload window.** A scan saved offline must reach the server within 2 hours of check-in closing. Part 1 used a 24-hour grace period as an example, which gave a photographed QR code a whole day of use.
- **Backup code rate limit.** After 5 wrong codes in one session, backup codes are blocked for that student. Scanning the live QR still works.

### Code structure changes

The code now follows the layers from the MVVM lecture: `model/` (plain data), `domain/` (pure Kotlin rules), `data/` (repository interfaces, fakes and device sources) and `ui/` (screens and ViewModels per feature). Navigation Compose replaced the hand-written screen switch, with separate student and committee graphs chosen by the signed-in account's role.

### Architecture as built

The Part 1 diagram (DG-02 in [Architecture](../4-1-architecture.md)) assumed paid Cloud Functions. This diagram shows the as-built app on Firebase's free Spark plan, with Firestore security rules enforcing the server checks and Room + WorkManager handling offline uploads.

**DG-02b Architecture as built (R4, R6)**

```mermaid
flowchart LR
  subgraph Device["Android App (Kotlin, Jetpack Compose, MVVM)"]
    UIS["Student Screens: Home, Explore, My Events, Check-in, Progress, Profile, Settings"]
    UIC["Committee screens: Events and submissions, Check-in and attendance, Account"]
    VM["ViewModels"]
    Dom["Domain Rules: Policy, BookingRules, AttendanceOutcomes, StreakCalculator, RecommendationRanker"]
    Repo["Repository Interfaces: Auth, Event, Booking, Attendance, Progress"]
    Queue[("Room Scan Queue (pending_scans) + WorkManager")]
    Sys["Device Sources: CameraX, ML Kit Scanner, Biometric Prompt, DataStore Device ID, Network Monitor"]
    DI["AppContainer builds every repository and selects Firebase or Fake"]

    UIS --> VM
    UIC --> VM
    VM --> Dom
    VM --> Repo
    Repo <--> Queue
    Repo --> Sys
    DI -.-> Repo
  end

  subgraph Firebase["Firebase Spark Backend (Release / Live)"]
    FB["Firebase Auth, Cloud Firestore, Firestore Security Rules"]
  end

  subgraph Tests["In-memory Backend (Debug / Automated Tests)"]
    Fake["FakeBackend: Bookings, Waitlist, Signed Rotating Codes, Claim Checks, Points Ledger"]
  end

  Office(["s-CPD Office: Office Web Console (Live) / Developer Menu (Debug)"])

  Repo -->|Book, Cancel, Check-in| FB
  Queue -->|WorkManager upload when online| FB
  Repo -.->|Used in debug and tests| Fake
  Office --> FB
  Office -.-> Fake
```

### Check-in and offline sync as built

This replaces DG-09 for the current app. The student's phone and the committee's list use different words on purpose: a scan still on a student's phone is **Pending sync**, and the committee sees **Awaiting sync** for any stage the server has not received yet.

**DG-09b Check-in and offline sync as built (R3, R4, R5)**

```mermaid
sequenceDiagram
  participant S as Student app
  participant Q as Room queue + WorkManager
  participant B as Firestore + Security Rules
  participant C as Committee list
  S->>S: Confirm identity with fingerprint or screen lock
  alt Student is online
    S->>B: Submit claim with request ID, token and device ID
    B->>B: Check account, booking, session, stage, signature, upload window and device
    B-->>S: Verified, or Rejected with a reason
  else Student is offline (QR scan only, backup codes need internet)
    S->>Q: Save claim
    S->>S: Show Pending sync (Saved on phone)
    Note over C,B: Committee list shows Awaiting sync
    Q->>B: Upload automatically when the network returns
    alt Accepted within 2 hours of check-in closing
      B-->>S: Verified
    else Uploaded too late or token invalid
      B-->>S: Rejected with reason, 0 points
    else Same phone used by another account
      B-->>S: Under review, 0 points until the office decides
      B-->>C: Row marked Under review
    end
  end
  opt Every required stage verified
    B->>B: Award 3 points once
  end
```

| Where it shows | Term | Meaning |
|---|---|---|
| Student's phone, one scan | Pending sync (Saved on phone) | Saved on the device, not yet uploaded |
| Committee attendee list | Awaiting sync | The server has not received this stage yet, and it may still arrive while the upload window is open |
| Student's history and committee list | Under review | The office is checking a flagged record. No points until it decides. |
| Student's history | Rejected, Incomplete attendance, No-show, Verified | Final outcomes, as in the status terms in [Status terms and data model](../4-3-status-and-data-model.md) |

Both came with the Firebase work: in the Firebase build, saved scans survive an app restart, and the committee list turns Awaiting sync into No-show when the 2-hour window ends. The in-memory debug build still keeps saved scans in memory only.

---

[Next: 7. User stories v2 →](7-user-stories-v2.md)
