# Live testing evidence

Testing was carried out on 7 December 2026 using two Pixel 2 API 31 emulators connected to the live Firebase backend.

## Attendance and offline sync

| Screenshot | Description |
|---|---|
| [01](01-booked-event.png) | Aisha's existing booking for Leadership Workshop. |
| [02](02-points-before-checkin.png) | 9 points and a 3-week streak before check-in. |
| [03](03-committee-live-checkin.png) | Committee check-in with rotating QR and backup code. |
| [04](04-arrival-verified.png) | Arrival verified using the backup code. |
| [05](05-checkpoint-pending-sync.png) | Checkpoint scanned offline and saved on the phone. No points awarded yet. |
| [06](06-checkpoint-synced.png) | Checkpoint automatically synced after reconnecting to Wi-Fi. Both stages verified. |
| [07](07-points-after-checkin.png) | Updated progress showing 12 points and a 4-week streak. |

## Booking and cancellation

| Screenshot | Description |
|---|---|
| [08](08-booking-confirmed.png) | Daniel's confirmed booking for Build with AI. |
| [09](09-booking-cancelled.png) | Booking successfully cancelled. |

## Outstanding testing

Shared-device flagging and office clearance remain untested due to the black camera preview encountered after switching student accounts. See [issue #3](https://github.com/k31k1w0n9/Group-M-sCPD-Tracker/issues/3).
