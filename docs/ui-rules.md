# s-CPD UI rule book (Refined v3)

These rules keep the Android app in line with the Figma file `Um4ZLQMFP2mEoEEnYOL8oM`, page "Refined v3".
Check every new or changed screen against them, then check it by screenshot on the Pixel 2 (API 31) emulator.

## 1. Words

- **Button labels are 1 or 2 words**, plain and concrete: "Book event", "Cancel booking", "Keep booking",
  "Save interests", "Sign out", "Continue". A hyphenated word counts as one ("Check-in").
  Never "Continue to sign in", "View in My Events" or "Browse recommended events".
- **Text links may run to 3 words** when they name a place ("Manage interests", "Recommended events").
- In-progress labels keep the verb and add an ellipsis: "Booking…", "Signing in…".
- **Hyphens only.** Use "-" for ranges and placeholders ("14:00-16:00", "Wk -1"). Never "–" (en dash)
  or "—" (em dash), in code strings, seed data or docs. A middle dot "·" may separate facts on one line.
- One headline, one short line of guidance. Don't repeat the headline in the body text.
- **Hero subtitles and empty or error states may be playful**: a short meme-style line that still says
  what the screen is for ("They party. You huss huss huss.", "Campus is still here. Our connection
  isn't.", "100% not a Rickroll. We checked." on the QR screens). One line on a Pixel 2, kind, no song
  lyrics, no in-jokes that hide meaning. Buttons, rules, errors about points and anything legal stay plain.

## 2. Buttons

- **Primary buttons are dark blue** (navy `colorScheme.primary`) with white text, full width, pill shape,
  `buttonHeight` tall (`PrimaryAction`). Teal is only for the Welcome role picker.
- **Secondary buttons** are white with a 1dp navy outline (`SecondaryAction`), and sit under the primary one.
- A screen has at most **one primary button**. Destructive actions in a form use a red outlined pill.
- Text buttons are for small in-card links (`TextButton`), never for the main action.

## 3. Headers and back

- Tab roots (Home, Explore, My Events, Progress, Profile; committee Events, Check-in, Account) use the
  campus hero that collapses to a navy bar (`CampusTabScaffold`). They have no back button.
- **Every other screen has a back button**: the navy `ShellTopBar(title, onBack)` with the arrow on the left.
  Pages drawn inside a tab (Your booking, Booking cancelled) count as non-tab screens.
- The system back gesture does the same as the back arrow.

## 4. Footers and bottom sheets

- **Pinned footer** (`BottomActionBar`): white, 1dp top divider, gutter side padding, 12dp top and
  bottom padding, 8dp between buttons. It sits directly on the tab bar or on the system navigation bar,
  never with an empty strip under it. Screens inside the tab shell don't add the navigation-bar inset
  again (the shell consumes it).
- **Bottom sheets** use `ActionSheet` only: drag handle, white, a title row (icon + title, optional
  Gilbert on the right), facts, then the primary and secondary buttons. Padding is the gutter at the
  sides, 8dp under the handle and 24dp under the last button, plus the system navigation bar inset.
  No spacer rows, no extra empty white space: the sheet is only as tall as its content.
- A finished action (booking cancelled) is a page with a back arrow, not a sheet or a dialog.

## 5. Cards and repeats

- Cards are white, 16dp radius, 16-20dp padding, 16dp apart, on the grey app background.
- **Show each card on one screen only.** The weekly streak lives on Progress; the live check-in card lives
  on Home and My Events; Profile is for the person and their settings; Notifications are reached from
  Profile only (not again from Settings); attendance history is opened from Progress only.
  A screen may link to another screen, but not copy its card.
- Empty and error states are one white card with Gilbert in the matching pose, a headline, one line and
  the actions under it (see Explore "A little too specific?" and "Campus is still here. Our connection isn't.").

## 6. Event details (one layout everywhere)

Student Event details, Your booking and the committee's read-only event all use `EventDetailsContent`,
top to bottom:

1. Poster, 16dp radius.
2. Title (headline), then one row of chips: interest tags and the points chip ("+3 pts").
3. Info card: Organiser, Date & time, Venue, Description. Each row is an icon tile, a small caps label
   and the value, with dividers between rows.
4. Places card: "Places" and "12 of 40 left", then the seat grid (navy taken, teal free).
5. Scans card (pale gold): "Needs 1 scan" or "Needs 2 scans", the timeline and the offline note.
6. Rules as small icon lines: cancel up to 2 hours before, contact the organiser.
7. Pinned footer: availability line, then one primary button ("Book event", "Join waitlist", "Check in").

Status banners (booked, waitlisted, cancelled by the organiser, offline) go above the poster.

## 7. Explore

- Filter chips are multi-select: tap several interests to see events in any of them; "All interests"
  clears them. Selected chips are navy with a tick.
- No results: Gilbert with a question mark, "A little too specific?", "No matches. Try clearing your
  filters.", then "Reset filters" (primary), "Clear search" (secondary) and the "Recommended events" link.
- Offline: Gilbert with the crossed Wi-Fi, "Campus is still here. Our connection isn't.", the gold
  "Saved bookings still work offline." strip and the next saved booking with "Saved bookings".

## 8. Progress and Profile

- Progress order: weekly streak card first, points ring, pending note, interest stamps, recent points,
  then the dark-blue "Attendance history" button.
- Profile: identity card, Account links (Privacy & settings, Notifications, Interests), Sign out.

## 9. Settings screens

- Notifications: "Reminders, on your terms", a card with Event and Streak reminders, a Quiet hours card
  with the window ("22:00-08:00" by default) and "Starts" and "Ends" fields that open a 24-hour time picker. Each row is a small icon, a title, one line, and a teal switch with "On" or "Off" under it.
- Interests (from Profile): "Current tags" card, the six tiles with "Selected" or "Tap to choose",
  then "Save interests". Tile artwork has a pure white background.

## 10. Navigation and data

- Switching tabs from a detail screen returns to the tab's root: going back to Home or Explore after
  booking never reopens the event you just booked.
- A count and the list it describes come from the same data: the committee Bookings screen counts the
  students it lists, and seed data keeps each event's booked counter equal to its booking records.
