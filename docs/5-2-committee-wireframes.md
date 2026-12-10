[s-CPD overview](../README.md) › **5. UI design and wireframes** › Committee

## 5. UI design and wireframes

*Part 2 of 2: Committee journeys. The [Student journeys](5-1-student-wireframes.md) are on the previous page. The s-CPD office reviews submissions in the backend, so it has no app screens.*

Like the student page, the images are screenshots of the debug build with the sample data, and each links to its Figma Refined v3 frame. Images marked *(Figma design)* are Figma renders of states the app doesn't show as their own screen: the loading, submitting, withdrawing and cancelling states, and an empty Events list. In the app, Withdraw and End check-in act straight away, and a successful submission returns to the Events list, so those Figma frames now show the screen the app shows next.

### Committee entry and access — R6

Committee members start at the same [role picker](5-1-student-wireframes.md#student-entry-and-interests--r6) as students. Sign-in checks the account's assigned role and society. The prototype uses approved test accounts.

| Committee sign-in | Sign-in error | Access not authorised |
|---|---|---|
| [<img src="images/committee/sign-in.png" alt="Committee sign-in" width="190" />](images/committee/sign-in.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=408-7477) | [<img src="images/committee/sign-in-error.png" alt="Sign-in error" width="190" />](images/committee/sign-in-error.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=408-7552) | [<img src="images/committee/access-not-authorised.png" alt="Access not authorised" width="190" />](images/committee/access-not-authorised.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=408-7632) |

### Committee dashboard — R1, R3, R6

Committee members land on Events, which shows each event's review status and bookings, with Create event at the top. The Check-in tab runs check-in for today's approved events.

| Dashboard | Loading *(Figma design)* |
|---|---|
| [<img src="images/committee/dashboard.png" alt="Committee dashboard" width="220" />](images/committee/dashboard.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=409-2850) | [<img src="images/committee/dashboard-loading.png" alt="Dashboard loading" width="220" />](images/committee/dashboard-loading.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=408-7715) |

### Event submissions — R1

Submissions groups drafts, pending reviews, decisions and approved events. Withdrawing a pending submission returns the same event to an editable draft. A final rejection shows the reason and closes the submission. Committee members can update a submission marked Changes requested and cancel an approved event. Each action shows its progress, retry and confirmed states.

[<img src="images/committee/submissions.png" alt="Submissions" width="250" />](images/committee/submissions.png)

**Submissions** · [Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=408-9680)

<details>
<summary>Create and submit an event</summary>

| Screen | Screen |
|---|---|
| **Create event**<br>[<img src="images/committee/create-event.png" alt="Create event" width="220" />](images/committee/create-event.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=408-8250) | **Submitting** *(Figma design)*<br>[<img src="images/committee/submitting.png" alt="Submitting" width="220" />](images/committee/submitting.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=408-9754) |
| **Submission retry**<br>[<img src="images/committee/submit-retry.png" alt="Submission retry" width="220" />](images/committee/submit-retry.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=408-9808) | **After submission — back to Events**<br>[<img src="images/committee/upcoming-events.png" alt="After submission — back to Events" width="220" />](images/committee/upcoming-events.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=408-9866) |

</details>

<details>
<summary>Review, withdrawal and rejection</summary>

| Screen | Screen |
|---|---|
| **Changes requested**<br>[<img src="images/committee/changes-requested.png" alt="Changes requested" width="220" />](images/committee/changes-requested.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=408-8072) | **Pending review**<br>[<img src="images/committee/pending-review.png" alt="Pending review" width="220" />](images/committee/pending-review.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=408-8153) |
| **Withdraw — from the event form**<br>[<img src="images/committee/create-event.png" alt="Withdraw — from the event form" width="220" />](images/committee/create-event.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=408-9917) | **Withdrawing** *(Figma design)*<br>[<img src="images/committee/withdrawing.png" alt="Withdrawing" width="220" />](images/committee/withdrawing.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=408-9975) |
| **Returned to draft**<br>[<img src="images/committee/withdrawn.png" alt="Returned to draft" width="220" />](images/committee/withdrawn.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=408-10029) | **Withdrawal retry**<br>[<img src="images/committee/withdraw-retry.png" alt="Withdrawal retry" width="220" />](images/committee/withdraw-retry.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=408-10088) |
| **Rejected submission**<br>[<img src="images/committee/rejected-decision.png" alt="Rejected submission" width="220" />](images/committee/rejected-decision.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=408-10446) |    |

</details>

<details>
<summary>Approved event cancellation</summary>

| Screen | Screen |
|---|---|
| **Approved event**<br>[<img src="images/committee/event-approved.png" alt="Approved event" width="220" />](images/committee/event-approved.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=408-7945) | **Confirm event cancellation**<br>[<img src="images/committee/cancel-confirm.png" alt="Confirm event cancellation" width="220" />](images/committee/cancel-confirm.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=408-8366) |
| **Cancelling event** *(Figma design)*<br>[<img src="images/committee/cancelling-event.png" alt="Cancelling event" width="220" />](images/committee/cancelling-event.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=408-10289) | **Cancelled event in Past**<br>[<img src="images/committee/cancel-success.png" alt="Cancelled event in Past" width="220" />](images/committee/cancel-success.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=408-10146) |
| **Cancellation retry**<br>[<img src="images/committee/cancel-retry.png" alt="Cancellation retry" width="220" />](images/committee/cancel-retry.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=408-10205) |    |

</details>

### Committee Events — R1, R2, R3

Upcoming events link to their bookings, and past events link to their attendance summaries.

[<img src="images/committee/upcoming-events.png" alt="Upcoming events" width="250" />](images/committee/upcoming-events.png)

**Upcoming events** · [Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=408-8664)

<details>
<summary>Past and empty events</summary>

| Screen | Screen |
|---|---|
| **Past events**<br>[<img src="images/committee/past-events.png" alt="Past events" width="220" />](images/committee/past-events.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=408-8544) | **Committee Events empty** *(Figma design)*<br>[<img src="images/committee/events-empty.png" alt="Committee Events empty" width="220" />](images/committee/events-empty.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=408-8447) |

</details>

### Check-in — R3, R4, R5

The Committee shows the rotating arrival or checkpoint QR with its short-lived backup code. The checkpoint view shows a countdown. End check-in closes it, and the screen then shows how long saved scans can still upload. An offline committee device pauses code refresh until it reconnects, while students can still upload scans they saved during the sync window.

[<img src="images/committee/arrival-qr.png" alt="Active arrival QR" width="250" />](images/committee/arrival-qr.png)

**Active arrival QR** · [Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=409-2900)

<details>
<summary>QR display and checkpoint closure</summary>

| Screen | Screen |
|---|---|
| **Checkpoint open**<br>[<img src="images/committee/checkpoint-qr.png" alt="Checkpoint open" width="220" />](images/committee/checkpoint-qr.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=420-2188) | **Offline — checkpoint QR paused**<br>[<img src="images/committee/checkpoint-offline.png" alt="Offline — checkpoint QR paused" width="220" />](images/committee/checkpoint-offline.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=420-2439) |
| **End check-in — closes straight away**<br>[<img src="images/committee/checkpoint-closed.png" alt="End check-in — closes straight away" width="220" />](images/committee/checkpoint-closed.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=420-3000) | **Check-in closed**<br>[<img src="images/committee/checkpoint-closed.png" alt="Check-in closed" width="220" />](images/committee/checkpoint-closed.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=420-3265) |

</details>

### Bookings and attendance — R2, R3, R4, R5

Before check-in opens, the bookings list shows each reservation as **Booked**. During and after the event, the Committee sees live attendance, claims awaiting sync and final outcomes. Missing uploads stay provisional until the sync deadline. At the deadline, one verified stage with the other required stage missing becomes **Incomplete attendance**, and **No-show** applies when the server received no claim. If an organiser never opens a required checkpoint, students with a verified arrival go to office review. **Under review** stays unresolved until an authorised decision.

[<img src="images/committee/bookings-list.png" alt="Event bookings" width="250" />](images/committee/bookings-list.png)

**Event bookings** · [Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=420-3366)

<details>
<summary>Attendance lists and summaries</summary>

| Screen | Screen |
|---|---|
| **Live attendee list**<br>[<img src="images/committee/live-attendees.png" alt="Live attendee list" width="220" />](images/committee/live-attendees.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=409-3120) | **Awaiting sync**<br>[<img src="images/committee/awaiting-sync.png" alt="Awaiting sync" width="220" />](images/committee/awaiting-sync.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=420-2916) |
| **Attendance summary**<br>[<img src="images/committee/final-summary.png" alt="Attendance summary" width="220" />](images/committee/final-summary.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=420-2692) | **Final attendee list**<br>[<img src="images/committee/final-attendees.png" alt="Final attendee list" width="220" />](images/committee/final-attendees.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=420-2792) |

</details>

### Committee account — R6

Committee members can check their verified club access and sign out after confirming.

[<img src="images/committee/account.png" alt="Committee account" width="250" />](images/committee/account.png)

**Committee account** · [Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=408-8814)

<details>
<summary>Sign-out</summary>

| Screen | Screen |
|---|---|
| **Sign-out confirmation**<br>[<img src="images/committee/sign-out.png" alt="Sign-out confirmation" width="220" />](images/committee/sign-out.png)<br>[Figma frame](https://www.figma.com/design/Um4ZLQMFP2mEoEEnYOL8oM/Mobile-Device-Programming?node-id=408-8868) |    |

</details>

---

[← Previous: Student wireframes](5-1-student-wireframes.md) · [Back to the overview](../README.md)
