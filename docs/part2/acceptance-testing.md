# Acceptance testing

Testing in progress as of 7 December 2026.

## Test environment

- Pixel 2, API 31 (Android 12)
- Application build: `177e1d8`
- Live Firebase backend for manual acceptance testing
- In-memory backend for automated regression testing
- Separate emulators for student and committee accounts

## Automated tests

| Test suite | Result |
|---|---|
| JVM unit tests | 189/189 passed |
| Instrumented tests | 30/30 applicable tests passed on rerun |

The initial instrumented test run reported 29 passes and four unsuccessful tests. Three required the Firebase-specific test configuration. The remaining test, `EventNotificationDeliveryTest`, passed when rerun separately.

The subsequent regression run passed all 30 applicable tests, with two Firebase-specific tests excluded by test assumptions.

## Live acceptance testing

Based on the acceptance criteria in [User stories v2](7-user-stories-v2.md).

| Story | Test performed | Result |
|---|---|---|
| US-04 | Browse approved events and open event details | Pass |
| US-05 | Book Build with AI and check the confirmed booking in My Events | Pass |
| US-06 | Cancel the booking before the cancellation cut-off | Pass |
| US-07 | Committee attendance count updates following student check-in | Pass |
| US-08 | Rotating check-in codes and opening the checkpoint | Pass |
| US-10 | Verify arrival using the six-digit backup code | Pass |
| US-11 | Scan checkpoint without internet and save locally | Pass |
| US-11 | Reconnect and upload the saved scan automatically | Pass |
| US-12 | Check the last synced status following upload | Pass |
| US-14 | No points awarded before both stages are verified | Pass |
| US-14 | Award 3 points after both stages are verified | Pass |
| US-16 | Sign in using student and committee accounts | Pass |
| US-16 | Reject incorrect credentials and clear password field | Pass |
| US-22 | Weekly streak updates from 3 to 4 weeks | Pass |
| US-25 | View approved event with locked details | Pass |
| US-27 | Sign out with no pending scans | Pass |
| AS-02 | Check in using two student accounts on the same device | Blocked |

Results apply to the individual tests listed above, not necessarily every acceptance criterion within each story.

## Offline attendance

Arrival was verified online using the backup code. Wi-Fi and mobile data were then disabled before scanning the checkpoint QR.

The checkpoint was saved on the device with the result shown as Pending sync and no points awarded. After reconnecting to Wi-Fi, the scan uploaded automatically without pressing Sync now.

Both attendance stages became Verified. The student's points increased from 9 to 12 and the weekly streak increased from 3 to 4 weeks.

[Screenshot evidence](../images/m3-demo/README.md)

## Exceptional conditions

| Condition | Result |
|---|---|
| No internet during QR scan | Pass |
| Network restored after offline scan | Pass |
| Incorrect sign-in credentials | Pass |
| App reopened with existing sign-in | Pass |
| Screen rotation | Pending |
| Largest font size | Pending |
| Camera permission denied | Pending |

## Issues found

- [Issue #3: QR scanner shows black preview after switching student accounts](https://github.com/k31k1w0n9/Group-M-sCPD-Tracker/issues/3). Restarting the app and cold-booting the emulator did not resolve the issue. Shared-device testing and office clearance remain outstanding.
- Intermittent notification delivery test failure during the initial instrumented test run. Passed on rerun; needs further testing.

## Remaining testing

- Event submission, approval, rejection and organiser cancellation.
- Recommendation ranking, search, booking limits, capacity changes, clashes and waitlist promotion.
- Invalid and expired QR codes, identity confirmation and backup code attempt limits.
- Offline queue persistence across app restarts, upload deadlines and duplicate submissions.
- Shared-device flagging, office clearance and points reversal.
- Role restrictions, privacy, own-club points restrictions and interest selection.
- Rotation, maximum font size and denied permissions.

Full live acceptance testing against all user stories and abuse stories is still in progress.
