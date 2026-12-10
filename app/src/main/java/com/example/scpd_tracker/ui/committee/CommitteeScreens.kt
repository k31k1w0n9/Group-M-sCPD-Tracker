package com.example.scpd_tracker.ui.committee

import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.ui.draw.alpha
import com.example.scpd_tracker.model.AttendanceOutcome
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.example.scpd_tracker.ui.theme.ScpdPalette
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.selected
import com.example.scpd_tracker.BuildConfig
import com.example.scpd_tracker.domain.EventFormValidator
import com.example.scpd_tracker.domain.Policy
import com.example.scpd_tracker.model.AttendanceMode
import com.example.scpd_tracker.model.AttendeeRow
import com.example.scpd_tracker.model.Event
import com.example.scpd_tracker.model.EventState
import com.example.scpd_tracker.model.ReviewStatus
import com.example.scpd_tracker.model.Stage
import com.example.scpd_tracker.ui.components.*
import com.example.scpd_tracker.ui.debug.DebugMenu
import com.example.scpd_tracker.ui.student.ShellTopBar
import com.example.scpd_tracker.ui.student.details.EventDetailsContent
import com.example.scpd_tracker.ui.theme.PillShape
import com.example.scpd_tracker.ui.theme.ScpdTheme
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneOffset

// ---- Dashboard ----------------------------------------------------------------------------------

@Composable
internal fun DashboardScreen(state: DashboardUiState, onCreate: () -> Unit, onOpen: (String) -> Unit, onBookings: (String) -> Unit) {
    val spacing = ScpdTheme.spacing
    CampusTabScaffold(
        title = "Events",
        subtitle = "Cook an event. Let it eat.",
        mascot = CampusMascot.Calendar,
        context = if (state.clubName.isNotBlank()) ({ CommitteeHeaderAccess(state.clubName) }) else null,
    ) {
        if (state.isOffline) OfflineBanner(body = "You're offline. Changes and check-in codes need a connection.")
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            ReadableWidth {
                Column(Modifier.padding(spacing.gutter), verticalArrangement = Arrangement.spacedBy(spacing.space3)) {
                    // Create event first, then the Upcoming / Past switch for the list under it.
                    var showPast by rememberSaveable { mutableStateOf(false) }
                    PrimaryAction("Create event", modifier = Modifier.testTag("create_event"), onClick = onCreate)
                    SegmentedTabs(listOf("Upcoming", "Past"), if (showPast) 1 else 0, { showPast = it == 1 }, Modifier.testTag("events_tabs"))
                    if (!showPast) {
                        state.upcoming.forEach { EventRow(it, "View bookings", onClick = { onBookings(it.id) }, onManage = { onOpen(it.id) }) }
                        state.pending.forEach { EventRow(it, "View submission") { onOpen(it.id) } }
                        state.changesRequested.forEach { EventRow(it, "Review feedback") { onOpen(it.id) } }
                        state.drafts.forEach { EventRow(it, "Edit draft") { onOpen(it.id) } }
                        if (!state.loading && listOf(state.upcoming, state.pending, state.drafts, state.changesRequested).all { it.isEmpty() }) {
                            Text("No upcoming events. Create one above.", style = MaterialTheme.typography.bodyLarge)
                        }
                    } else {
                        state.past.forEach { EventRow(it, "Attendance summary") { onBookings(it.id) } }
                        state.closed.forEach { EventRow(it, "View") { onOpen(it.id) } }
                        if (!state.loading && state.past.isEmpty() && state.closed.isEmpty()) {
                            Text("No past events yet.", style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    Text("The s-CPD office reviews each event before it goes live.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** "28 / 40 booked" with the share on the right and the seat blocks underneath. */
@Composable
private fun BookedBar(booked: Int, capacity: Int) {
    val colors = MaterialTheme.colorScheme
    val share = booked / capacity.coerceAtLeast(1).toFloat()
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("$booked / $capacity booked", style = MaterialTheme.typography.titleSmall)
            Text("${(share * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        // One block per place (navy taken, teal free), the same seat map as Bookings; very large events fall back to a bar.
        if (capacity in 1..SEAT_GRID_MAX) SeatGrid(booked, capacity, compact = true)
        else LinearProgressIndicator(
            progress = { share }, modifier = Modifier.fillMaxWidth().height(6.dp), color = colors.primary,
            trackColor = ScpdPalette.Navy200, drawStopIndicator = {}, gapSize = 0.dp,
        )
    }
}

@Composable
private fun Section(title: String, events: List<Event>, row: @Composable (Event) -> Unit) {
    if (events.isEmpty()) return
    Text(title, Modifier.semantics { heading() }.padding(top = ScpdTheme.spacing.space3), style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp))
    events.forEach { row(it) }
}

@Composable
private fun ReviewChip(event: Event) {
    val colors = MaterialTheme.colorScheme
    when {
        event.isCancelled -> TagChip("Cancelled", colors.errorContainer, colors.onErrorContainer, Icons.Rounded.Flag)
        event.reviewStatus == ReviewStatus.Approved -> TagChip("Approved", colors.secondaryContainer, colors.onSecondaryContainer, Icons.Rounded.CheckCircle)
        event.reviewStatus == ReviewStatus.PendingReview -> TagChip("Pending review", colors.tertiaryContainer, colors.onTertiaryContainer)
        event.reviewStatus == ReviewStatus.ChangesRequested -> TagChip("Changes requested", colors.errorContainer, colors.onErrorContainer)
        event.reviewStatus == ReviewStatus.Rejected -> TagChip("Rejected", colors.errorContainer, colors.onErrorContainer, Icons.Rounded.Flag)
        else -> TagChip("Draft", colors.primaryContainer, colors.onSurface, Icons.Rounded.Edit)
    }
}

/** Date and time, then the room, each on its own line with an icon instead of dot separators. */
@Composable
private fun WhenWhere(event: Event, emphasis: Boolean = false) {
    val color = if (emphasis) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
    val style = if (emphasis) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        listOf(Icons.Rounded.Schedule to "${event.dateLabel}, ${event.timeLabel}", Icons.Rounded.Place to event.venue).forEach { (icon, text) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, contentDescription = null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(text, style = style, color = color)
            }
        }
    }
}

/** Figma v3 "Event card" strokes (frame 408:8664): 1dp, coloured by review status, grey for the rest. */
private fun cardBorder(event: Event): Color = when {
    event.isCancelled || event.reviewStatus == ReviewStatus.Rejected -> ScpdPalette.Navy200
    event.reviewStatus == ReviewStatus.Approved -> ScpdPalette.Teal500
    event.reviewStatus == ReviewStatus.PendingReview -> ScpdPalette.Gold500
    // #DE060A at 20% on white, as a solid colour (no opacity tints).
    event.reviewStatus == ReviewStatus.ChangesRequested -> Color(0xFFF8CDCE)
    else -> ScpdPalette.Navy200
}

@Composable
private fun EventRow(event: Event, action: String, onManage: (() -> Unit)? = null, onClick: () -> Unit) {
    // v3 frame 408:8664: status chips, title, club, when and where, booked bar with a note, dashed divider, one button.
    val spacing = ScpdTheme.spacing
    val colors = MaterialTheme.colorScheme
    val approved = event.reviewStatus == ReviewStatus.Approved && !event.isCancelled
    Surface(
        onClick = onManage ?: onClick, color = colors.surfaceContainerLowest, shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, cardBorder(event)), modifier = Modifier.testTag("committee_event"),
    ) {
        Column(Modifier.fillMaxWidth().padding(spacing.space4), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { ReviewChip(event) }
                if (approved) TagChip("Locked", colors.primaryContainer, colors.onSurfaceVariant, Icons.Rounded.Lock)
            }
            Text(event.title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(event.clubName, style = MaterialTheme.typography.titleSmall, color = colors.onSurfaceVariant)
            WhenWhere(event)
            if (event.pointsRequested) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Star, contentDescription = null, Modifier.size(16.dp), tint = colors.onSurfaceVariant)
                    Text(
                        "${Policy.POINTS_PER_EVENT} s-CPD points" + if (approved) "" else " requested",
                        style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
                    )
                }
            }
            BookedBar(event.bookedCount, event.capacity)
            val note = when {
                event.isCancelled -> event.cancelReason?.let { "Cancelled: $it" }
                approved -> "${event.placesLeft} places left"
                event.reviewStatus == ReviewStatus.PendingReview ->
                    event.submittedAt?.let { "Submitted ${it.format(java.time.format.DateTimeFormatter.ofPattern("d MMM"))}. Not public yet." } ?: "Not public yet."
                event.reviewComment != null -> "s-CPD office: ${event.reviewComment}"
                event.reviewStatus == ReviewStatus.Draft -> "Not submitted yet."
                else -> null
            }
            note?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant) }
            TicketPerforation(cardPadding = spacing.space4, notchColor = colors.background)
            SecondaryAction(action, Modifier.testTag(if (onManage != null) "view_bookings" else "event_action"), onClick = onClick)
        }
    }
}

@Composable
internal fun CheckInHubScreen(state: DashboardUiState, onRun: (String) -> Unit) {
    val spacing = ScpdTheme.spacing
    CampusTabScaffold(
        title = "Check-in",
        subtitle = "Doors open. QR locked in.",
        mascot = CampusMascot.Scan,
        context = if (state.clubName.isNotBlank()) ({ CommitteeHeaderAccess(state.clubName) }) else null,
    ) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            ReadableWidth {
                Column(Modifier.padding(spacing.gutter), verticalArrangement = Arrangement.spacedBy(spacing.space3)) {
                    Text("Today's events", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp))
                    if (state.runnable.isEmpty()) Text("No approved events today. Check-in opens on the event day.", style = MaterialTheme.typography.bodyLarge)
                    state.runnable.forEach { event -> TodayRow(event) { onRun(event.id) } }
                    Text("Only approved events show here, on the day they run.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** A card on the Check-in tab: open or ready, when and where, how many booked, and the one action. */
@Composable
private fun TodayRow(event: Event, onClick: () -> Unit) {
    val spacing = ScpdTheme.spacing
    val colors = MaterialTheme.colorScheme
    val open = event.state == EventState.CheckInOpen
    Surface(onClick = onClick, color = colors.surfaceContainerLowest, shape = MaterialTheme.shapes.large, modifier = Modifier.testTag("committee_event")) {
        Column(Modifier.fillMaxWidth().padding(spacing.space4), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (open) TagChip("Check-in open", colors.secondaryContainer, colors.onSecondaryContainer, Icons.Rounded.QrCode2)
            else TagChip("Approved", colors.primaryContainer, colors.onSurface, Icons.Rounded.Lock)
            Text(event.title, Modifier.padding(top = spacing.space1), style = MaterialTheme.typography.titleMedium)
            WhenWhere(event)
            Text("${event.bookedCount} booked, ${if (event.requiresCheckpoint) "arrival and checkpoint scans" else "arrival scan only"}", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            Text(if (open) "Show QR" else "Start check-in", Modifier.padding(top = spacing.space1), style = MaterialTheme.typography.labelLarge, color = colors.onSecondaryContainer)
        }
    }
}

@Composable
private fun CommitteeHeaderAccess(clubName: String) {
    // Plain line on the hero; the verified status lives on the Account tab.
    Text(
        "Logged in as: $clubName", style = MaterialTheme.typography.labelLarge, color = ScpdTheme.colors.onHero,
        maxLines = 1, overflow = TextOverflow.Ellipsis,
    )
}

/**
 * Committee Account, after Figma frame 53: the person, then the club seat (club, position, committee role) and the
 * university details (email, student ID), the verified note and sign-out with a confirm sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CommitteeAccountScreen(
    user: com.example.scpd_tracker.model.UserProfile?,
    onSignOut: () -> Unit,
    onNotifications: () -> Unit = {},
    onContactOffice: () -> Unit = {},
) {
    val spacing = ScpdTheme.spacing
    val colors = MaterialTheme.colorScheme
    var debug by remember { mutableStateOf(false) }
    var confirm by rememberSaveable { mutableStateOf(false) }
    val name = user?.displayName.orEmpty()
    val seat = user?.primaryMembership
    val clubName = seat?.clubName ?: name
    CampusTabScaffold(title = "Account", subtitle = "Great power, great admin, huge aura.") {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            ReadableWidth {
                Column(Modifier.padding(spacing.gutter), verticalArrangement = Arrangement.spacedBy(spacing.space4)) {
                    val initials = name.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
                    IdentityCard(initials, Modifier.testTag("committee_account_card"), avatarTag = "committee_avatar") {
                        Text(name, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                        if (seat != null && seat.position.isNotBlank()) {
                            Text("${seat.position}, $clubName", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
                        }
                        TagChip("Access verified", colors.secondaryContainer, colors.onSecondaryContainer, Icons.Rounded.CheckCircle)
                    }
                    Surface(color = colors.surfaceContainerLowest, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth().testTag("committee_details_card")) {
                        Column(Modifier.padding(horizontal = spacing.space4, vertical = spacing.space2)) {
                            AccountField("Club", clubName, divider = false)
                            if (seat != null && seat.position.isNotBlank()) AccountField("Position", seat.position)
                            AccountField("Committee role", seat?.access?.label ?: "Committee member")
                            user?.email?.takeIf { it.isNotBlank() }?.let { AccountField("University email", it) }
                            user?.studentId?.let { AccountField("Student ID", it) }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.space2)) {
                        ActionRow("Notifications", Icons.Rounded.NotificationsNone, onNotifications, supporting = "Review decisions and check-in reminders")
                        ActionRow("Contact office", Icons.Rounded.MailOutline, onContactOffice, supporting = "Questions about a review or attendance record")
                    }
                    SecondaryAction("Sign out") { confirm = true }
                    if (BuildConfig.DEBUG) ActionRow("Developer menu", Icons.Rounded.BugReport, { debug = true }, supporting = "Play the s-CPD office in the demo")
                }
            }
        }
    }
    if (debug) DebugMenu(onDismiss = { debug = false })
    if (confirm) SignOutSheet(pendingScans = 0, onConfirm = { confirm = false; onSignOut() }, onDismiss = { confirm = false }, savedNote = "Your club's events stay saved.")
}

@Composable
private fun AccountField(label: String, value: String, modifier: Modifier = Modifier, divider: Boolean = true) {
    Column(modifier.fillMaxWidth()) {
        if (divider) HorizontalDivider(color = ScpdPalette.Navy100) // v3 frame 53 uses the faint #F3F4F5 rule
        Column(Modifier.padding(vertical = 12.dp).semantics(mergeDescendants = true) {}) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall)
        }
    }
}

// ---- Event form ---------------------------------------------------------------------------------

@Composable
internal fun EventFormScreen(state: EventFormUiState, vm: EventFormViewModel, onBack: () -> Unit) {
    val spacing = ScpdTheme.spacing
    val form = state.form
    val errors = state.errors
    val editable = !state.isLocked && state.status != ReviewStatus.PendingReview
    // After a blocked submit, scroll to the first field with an error and put the cursor in it.
    val bringers = remember { EventFormValidator.FIELD_ORDER.associateWith { BringIntoViewRequester() } }
    val focusers = remember { EventFormValidator.FIELD_ORDER.associateWith { FocusRequester() } }
    val latestErrors by rememberUpdatedState(errors)
    LaunchedEffect(state.invalidSubmits) {
        if (state.invalidSubmits == 0) return@LaunchedEffect
        val first = snapshotFlow { EventFormValidator.firstInvalid(latestErrors) }.filterNotNull().first()
        bringers.getValue(first).bringIntoView()
        // Dates and tags have no text cursor; scrolling them into view is enough.
        if (first !in setOf(EventFormValidator.START, EventFormValidator.END, EventFormValidator.TAGS)) focusers.getValue(first).requestFocus()
    }
    fun at(key: String) = Modifier.bringIntoViewRequester(bringers.getValue(key))
    fun field(key: String) = at(key).focusRequester(focusers.getValue(key))
    Column(Modifier.fillMaxSize()) {
        ShellTopBar(if (state.isNew) "Create event" else if (editable) "Edit event" else "Event details", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            ReadableWidth {
                Column(Modifier.padding(spacing.gutter), verticalArrangement = Arrangement.spacedBy(spacing.space3)) {
                    state.error?.let { StatusBanner("Not saved", body = it, tone = BannerTone.Warning) }
                    when {
                        state.isApproved -> StatusBanner("Approved events can't be changed", body = "Cancel and resubmit instead. Booked students are told why.", tone = BannerTone.Info)
                        state.status == ReviewStatus.Rejected -> StatusBanner("Rejected by the s-CPD office", body = state.reviewComment, tone = BannerTone.Warning)
                        state.status == ReviewStatus.ChangesRequested -> StatusBanner("Changes requested", body = state.reviewComment, tone = BannerTone.Warning)
                        state.status == ReviewStatus.PendingReview -> StatusBanner("Waiting for review", body = "Withdraw it to make changes.")
                    }
                    val saved = state.event
                    if (!editable && saved != null) {
                        EventDetailsContent(saved, showRules = false)
                        if (state.isApproved) CancelEventSection(state, vm)
                        return@Column
                    }
                    Field("Title", form.title, errors[EventFormValidator.TITLE]?.message, editable, vm::onTitle, "event_title", modifier = field(EventFormValidator.TITLE))
                    PosterPicker(form.posterUri, form.posterLabel, editable, vm::onPoster)
                    Field("Description", form.description, errors[EventFormValidator.DESCRIPTION]?.message, editable, vm::onDescription, "event_description", singleLine = false, modifier = field(EventFormValidator.DESCRIPTION))
                    Field("Venue", form.venue, errors[EventFormValidator.VENUE]?.message, editable, vm::onVenue, "event_venue", modifier = field(EventFormValidator.VENUE))
                    AttachmentButton("Venue approval", form.venueDocLabel, editable, arrayOf("image/png", "image/jpeg", "application/pdf"), "venue_doc", vm::onVenueDoc)
                    DateTimeField("Starts", form.start, errors[EventFormValidator.START]?.message, editable, vm::onStart, at(EventFormValidator.START))
                    DateTimeField("Ends", form.end, errors[EventFormValidator.END]?.message, editable, vm::onEnd, at(EventFormValidator.END))
                    Field("Capacity", form.capacity, errors[EventFormValidator.CAPACITY]?.message, editable, vm::onCapacity, "event_capacity", number = true, modifier = field(EventFormValidator.CAPACITY))
                    Text("Interest tags (1 to 3)", at(EventFormValidator.TAGS), style = MaterialTheme.typography.titleSmall)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(spacing.space2)) {
                        Policy.INTEREST_CATEGORIES.forEach { tag ->
                            FilterChip(selected = tag in form.tags, onClick = { if (editable) vm.onToggleTag(tag) }, label = { Text(tag) }, shape = PillShape, enabled = editable, leadingIcon = if (tag in form.tags) ({ Icon(Icons.Rounded.Check, contentDescription = null, Modifier.size(18.dp)) }) else null)
                        }
                    }
                    errors[EventFormValidator.TAGS]?.let { Text(it.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    Text("Attendance", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.space2)) {
                        FilterChip(form.attendanceMode == AttendanceMode.ArrivalOnly, { if (editable) vm.onMode(AttendanceMode.ArrivalOnly) }, { Text("Arrival scan") }, enabled = editable, shape = PillShape, leadingIcon = if (form.attendanceMode == AttendanceMode.ArrivalOnly) ({ Icon(Icons.Rounded.Check, contentDescription = null, Modifier.size(18.dp)) }) else null)
                        FilterChip(form.attendanceMode == AttendanceMode.ArrivalAndCheckpoint, { if (editable) vm.onMode(AttendanceMode.ArrivalAndCheckpoint) }, { Text("Arrival and checkpoint") }, enabled = editable, shape = PillShape, leadingIcon = if (form.attendanceMode == AttendanceMode.ArrivalAndCheckpoint) ({ Icon(Icons.Rounded.Check, contentDescription = null, Modifier.size(18.dp)) }) else null)
                    }
                    Row(
                        Modifier.toggleable(value = form.pointsRequested, enabled = editable, role = androidx.compose.ui.semantics.Role.Switch, onValueChange = { vm.onPointsRequested(it) }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Request s-CPD points", style = MaterialTheme.typography.titleSmall)
                            Text("The office grants 3 points per verified attendee if it approves.", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = form.pointsRequested, onCheckedChange = null, enabled = editable)
                    }
                    if (form.pointsRequested) {
                        Field("Why it earns points", form.pointsJustification, errors[EventFormValidator.JUSTIFICATION]?.message, editable, vm::onJustification, "event_justification", singleLine = false, modifier = field(EventFormValidator.JUSTIFICATION))
                    }
                    if (state.isApproved) CancelEventSection(state, vm)
                }
            }
        }
        BottomActionBar {
            when {
                editable -> {
                    PrimaryAction(if (state.isSaving) "Submitting…" else "Submit", enabled = !state.isSaving, onClick = vm::submit)
                    SecondaryAction("Save draft", onClick = vm::saveDraft)
                    if (state.status == ReviewStatus.Draft && !state.isNew) DeleteDraftAction(vm::deleteDraft)
                }
                state.status == ReviewStatus.PendingReview -> SecondaryAction("Withdraw", onClick = vm::withdraw)
                else -> SecondaryAction("Back", onClick = onBack)
            }
        }
    }
}

@Composable
private fun CancelEventSection(state: EventFormUiState, vm: EventFormViewModel) {
    val spacing = ScpdTheme.spacing
    var open by rememberSaveable { mutableStateOf(false) }
    HorizontalDivider()
    if (!open) {
        SecondaryAction("Cancel event") { open = true }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(spacing.space2)) {
        Text("Cancel the event?", style = MaterialTheme.typography.titleMedium)
        Text("Bookings close and every booked student sees your reason.", style = MaterialTheme.typography.bodyMedium)
        OutlinedTextField(
            state.cancelReason, vm::onCancelReason, Modifier.fillMaxWidth().testTag("cancel_reason"),
            label = { Text("Reason for students") }, isError = state.cancelError != null,
            supportingText = { state.cancelError?.let { Text(it) } },
        )
        OutlinedButton(
            onClick = vm::cancelEvent, shape = PillShape, border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth().heightIn(min = ScpdTheme.spacing.buttonHeight).testTag("confirm_cancel_event"),
        ) { Text("Cancel event", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelLarge) }
        SecondaryAction("Keep event") { open = false }
    }
}

@Composable
private fun Field(
    label: String, value: String, error: String?, enabled: Boolean, onChange: (String) -> Unit, tag: String,
    singleLine: Boolean = true, number: Boolean = false, modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value, onValueChange = onChange, modifier = modifier.fillMaxWidth().testTag(tag),
        label = { Text(label) }, enabled = enabled, singleLine = singleLine, minLines = if (singleLine) 1 else 3,
        isError = error != null, supportingText = error?.let { { Text(it) } },
        keyboardOptions = if (number) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
    )
}

/** A read-only field that opens a date picker, then a time picker. Times are Malaysia time. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateTimeField(label: String, value: java.time.ZonedDateTime?, error: String?, enabled: Boolean, onPick: (java.time.ZonedDateTime) -> Unit, modifier: Modifier = Modifier) {
    var step by remember { mutableIntStateOf(0) } // 0 closed, 1 date, 2 time
    var pickedDate by remember { mutableStateOf<java.time.LocalDate?>(null) }
    OutlinedButton(onClick = { if (enabled) step = 1 }, modifier = modifier.fillMaxWidth().heightIn(min = 56.dp), enabled = enabled, shape = MaterialTheme.shapes.medium) {
        Column(Modifier.fillMaxWidth()) {
            Text(label, style = MaterialTheme.typography.labelSmall)
            Text(value?.shortLabel() ?: "Choose date and time", style = MaterialTheme.typography.bodyLarge)
        }
    }
    error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
    if (step == 1) {
        val dateState = rememberDatePickerState(initialSelectedDateMillis = (value?.toLocalDate() ?: java.time.LocalDate.now(Policy.ZONE)).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { step = 0 },
            confirmButton = {
                TextButton(onClick = {
                    pickedDate = dateState.selectedDateMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
                    step = if (pickedDate != null) 2 else 0
                }) { Text("Next") }
            },
            dismissButton = { TextButton(onClick = { step = 0 }) { Text("Cancel") } },
        ) { DatePicker(dateState) }
    }
    if (step == 2) {
        val timeState = rememberTimePickerState(initialHour = value?.hour ?: 14, initialMinute = value?.minute ?: 0, is24Hour = true)
        AlertDialog(
            onDismissRequest = { step = 0 },
            confirmButton = {
                TextButton(onClick = {
                    pickedDate?.let { onPick(it.atTime(LocalTime.of(timeState.hour, timeState.minute)).atZone(Policy.ZONE)) }
                    step = 0
                }) { Text("Done") }
            },
            dismissButton = { TextButton(onClick = { step = 0 }) { Text("Cancel") } },
            text = { TimePicker(timeState) },
        )
    }
}

// ---- Check-in display ---------------------------------------------------------------------------

@Composable
internal fun CommitteeCheckInScreen(
    state: CommitteeCheckInUiState,
    onBack: () -> Unit,
    onOpen: () -> Unit,
    onOpenCheckpoint: () -> Unit,
    onEnd: () -> Unit,
    onAttendees: () -> Unit,
) {
    val spacing = ScpdTheme.spacing
    val event = state.event
    Column(Modifier.fillMaxSize()) {
        ShellTopBar(event?.title ?: "Check-in", onBack)
        if (state.isOffline) OfflineBanner(body = "No connection: codes paused. Students can't check in until you reconnect.")
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            ReadableWidth {
                Column(Modifier.fillMaxWidth().padding(spacing.gutter), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(spacing.space3)) {
                    state.error?.let { StatusBanner("Couldn't update check-in", body = it, tone = BannerTone.Warning) }
                    val colors = MaterialTheme.colorScheme
                    // At most ~260dp, so the code, the count and the actions all fit on a Pixel 2.
                    val qrSize = Modifier.padding(spacing.space3).widthIn(max = 260.dp).fillMaxWidth(0.62f).aspectRatio(1f)
                    when {
                        state.sessionOpen && state.code != null -> {
                            TagChip(if (state.stage == Stage.Checkpoint) "Checkpoint code" else "Arrival code", colors.secondaryContainer, colors.onSecondaryContainer)
                            Surface(color = Color.White, shape = MaterialTheme.shapes.large) {
                                QrImage(state.code.qrPayload, qrSize.testTag("live_qr"))
                            }
                            Text(state.code.backupCode.chunked(3).joinToString(" "), style = MaterialTheme.typography.displaySmall, modifier = Modifier.testTag("backup_code_display"))
                            Text("New code in ${state.secondsLeft} s", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                            Text("Scan me. Not a Rickroll, promise.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        }
                        state.sessionOpen -> {
                            // A faded code with a pause mark, so nobody tries to scan a stale QR.
                            Surface(color = Color.White, shape = MaterialTheme.shapes.large) {
                                Box(contentAlignment = Alignment.Center) {
                                    QrImage(event?.id.orEmpty(), qrSize.alpha(0.15f), description = "Codes paused")
                                    Icon(Icons.Rounded.Pause, contentDescription = null, Modifier.size(56.dp), tint = colors.onSurface)
                                }
                            }
                            Text("No connection: codes paused.", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                            Text("Codes start again by themselves when you reconnect. Scans students already saved still count.", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = colors.onSurfaceVariant)
                        }
                        state.sessionClosed -> {
                            val until = event?.checkInClosedAt?.plus(Policy.OFFLINE_UPLOAD_WINDOW)?.atZone(Policy.ZONE)?.format(HourMinute)
                            StatusBanner("Check-in closed", body = "Saved scans can still upload for 2 hours" + (until?.let { ", until $it." } ?: "."), tone = BannerTone.Success)
                        }
                        else -> {
                            StatusBanner("Check-in hasn't started", body = "Start check-in when students arrive. The QR and code change every 30 seconds.", tone = BannerTone.Neutral)
                            event?.let { NotStartedCard(it, state.bookedCount) }
                        }
                    }
                    if (state.sessionOpen || state.sessionClosed) {
                        Text(state.countLabel, style = MaterialTheme.typography.titleLarge, modifier = Modifier.testTag("checked_in_count"))
                        if (event?.requiresCheckpoint == true && (event.checkpointOpen || state.sessionClosed)) {
                            Text("${state.checkpointCount} at the checkpoint", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        }
                        if (state.flaggedCount > 0) TagChip("${state.flaggedCount} flagged for review", colors.errorContainer, colors.onErrorContainer, Icons.Rounded.Flag)
                        if (event?.requiresCheckpoint == true) {
                            Surface(color = colors.surfaceContainerLowest, shape = MaterialTheme.shapes.large) {
                                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("CHECKPOINT TIMING", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                                    ScanTimeline(event, arrival = com.example.scpd_tracker.model.StageStatus.NOT_SCANNED)
                                }
                            }
                        }
                    }
                }
            }
        }
        BottomActionBar {
            when {
                state.sessionOpen -> {
                    val canOpenCheckpoint = event?.requiresCheckpoint == true && !event.checkpointOpen && !state.isOffline
                    if (canOpenCheckpoint) {
                        PrimaryAction("Open checkpoint", enabled = !state.busy, onClick = onOpenCheckpoint)
                        SecondaryAction("Attendees", modifier = Modifier.testTag("attendees_button"), onClick = onAttendees)
                        SecondaryAction("End check-in", onClick = onEnd)
                    } else {
                        PrimaryAction("Attendees", modifier = Modifier.testTag("attendees_button"), onClick = onAttendees)
                        SecondaryAction("End check-in", onClick = onEnd)
                    }
                }
                !state.sessionClosed -> PrimaryAction("Start check-in", enabled = !state.busy && !state.isOffline, onClick = onOpen)
                else -> PrimaryAction("Attendees", modifier = Modifier.testTag("attendees_button"), onClick = onAttendees)
            }
        }
    }
}

/** Before check-in: when and where, the scans it needs, and a reminder that the screen stays awake. */
@Composable
private fun NotStartedCard(event: Event, booked: Int) {
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.surfaceContainerLowest, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            WhenWhere(event, emphasis = true)
            Text("${if (event.requiresCheckpoint) "Arrival scan and one checkpoint scan" else "Arrival scan only"}. $booked booked.", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            Text("Keep this screen open at the door. It stays awake while check-in is open.", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
    }
}

private val HourMinute = java.time.format.DateTimeFormatter.ofPattern("HH:mm")

// ---- Attendees ----------------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AttendeesScreen(state: AttendeesUiState, onFilter: (AttendeeFilter) -> Unit, onBack: () -> Unit) {
    val spacing = ScpdTheme.spacing
    val started = state.event?.let { it.state == EventState.CheckInOpen || it.state == EventState.CheckInClosed } == true
    // Inside the upload window after check-in closes, a missing stage may still arrive from a student's phone (SQA finding P1).
    val closed = state.awaitingSync
    Column(Modifier.fillMaxSize()) {
        ShellTopBar(if (started) "Attendance" else "Bookings", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            ReadableWidth {
                Column(Modifier.padding(spacing.gutter), verticalArrangement = Arrangement.spacedBy(spacing.space3)) {
                    val event = state.event
                    event?.let {
                        Column { Text(it.title, style = MaterialTheme.typography.titleMedium); Text(it.dateLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                    val closedAt = event?.checkInClosedAt?.atZone(Policy.ZONE)
                    val uploadEnds = closedAt?.plus(Policy.OFFLINE_UPLOAD_WINDOW)?.format(HourMinute)
                    when {
                        state.awaitingSync -> StatusBanner(
                            "Awaiting sync", tone = BannerTone.Warning, icon = Icons.Rounded.HourglassTop,
                            body = "Check-in closed at ${closedAt?.format(HourMinute)}. Students who scanned offline have until $uploadEnds to upload. Counts can still change.",
                        )
                        state.isFinal -> StatusBanner("Final attendance", tone = BannerTone.Neutral, body = "The upload window closed at $uploadEnds. The s-CPD office can still correct records.")
                        !started && event != null -> BookingsSummary(event, state.booked, state.waitlisted)
                    }
                    if (started) OutcomeSummary(state)
                    if (started) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.filters.forEach { f -> FilterPill("${f.label} (${state.counts[f] ?: 0})", state.filter == f) { onFilter(f) } }
                        }
                    }
                    if (state.rows.isEmpty()) Text(if (started) "Nobody here yet." else "No bookings yet.", style = MaterialTheme.typography.bodyLarge)
                    val checkpoint = event?.requiresCheckpoint == true
                    state.rows.forEach { AttendeeCard(it, started, checkpoint, closed, if (state.isFinal) it.outcome(checkpoint) else null) }
                }
            }
        }
    }
}

/** v3 filter pill: white with a 1dp Navy200 outline, or solid navy when selected; 12sp label. */
@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick, shape = PillShape,
        color = if (selected) colors.primary else colors.surfaceContainerLowest,
        contentColor = if (selected) colors.onPrimary else colors.onSurface,
        border = if (selected) null else BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.semantics { this.selected = selected },
    ) {
        Text(
            label, Modifier.heightIn(min = 32.dp).wrapContentHeight().padding(horizontal = 12.dp),
            style = if (selected) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium),
        )
    }
}

/** Bookings before the event: places taken as a seat grid, and what happens when someone cancels. */
@Composable
private fun BookingsSummary(event: Event, booked: Int, waitlisted: Int) {
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.surfaceContainerLowest, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("$booked of ${event.capacity} places booked" + if (waitlisted > 0) ", $waitlisted on the waitlist" else "", style = MaterialTheme.typography.titleSmall)
            if (event.capacity in 1..SEAT_GRID_MAX) SeatGrid(booked, event.capacity)
            Text("When someone cancels, the first student on the waitlist is booked by themselves. Check-in opens on the event day.", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
    }
}

/** Outcome counts as a 2 by 2 grid of tiles (Figma "Attendance"). While check-in runs, the open stages read "so far". */
@Composable
private fun OutcomeSummary(state: AttendeesUiState) {
    val colors = MaterialTheme.colorScheme
    val final = state.isFinal
    @Composable
    fun RowScope.Tile(outcome: AttendanceOutcome, label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color) {
        Surface(color = colors.primaryContainer, shape = MaterialTheme.shapes.medium, modifier = Modifier.weight(1f)) {
            Column(Modifier.padding(12.dp).semantics(mergeDescendants = true) {}) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(icon, contentDescription = null, Modifier.size(18.dp), tint = tint)
                    Text("${state.outcomes[outcome] ?: 0}", style = MaterialTheme.typography.headlineSmall)
                }
                Text(label, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
        }
    }
    Surface(color = colors.surfaceContainerLowest, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Summary · ${state.booked} booked", Modifier.testTag("attendance_summary"), style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tile(AttendanceOutcome.VERIFIED, "Verified · +${Policy.POINTS_PER_EVENT} each", Icons.Rounded.CheckCircle, colors.onSecondaryContainer)
                Tile(AttendanceOutcome.INCOMPLETE, if (final) "Incomplete" else "No checkpoint yet", Icons.Rounded.WarningAmber, colors.error)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tile(AttendanceOutcome.NO_SHOW, if (final) "No-show" else "Not arrived yet", Icons.Rounded.Flag, colors.onSurfaceVariant)
                Tile(AttendanceOutcome.UNDER_REVIEW, "Under review", Icons.Rounded.HourglassTop, colors.onTertiaryContainer)
            }
            if (final) Text(
                "Incomplete: arrived but missed the checkpoint. No-shows count towards the ${Policy.NO_SHOW_PAUSE_THRESHOLD}-per-semester booking pause.",
                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun OutcomePill(outcome: AttendanceOutcome) {
    val colors = MaterialTheme.colorScheme
    when (outcome) {
        AttendanceOutcome.VERIFIED -> TagChip("Verified +${Policy.POINTS_PER_EVENT}", colors.secondaryContainer, colors.onSecondaryContainer)
        AttendanceOutcome.UNDER_REVIEW -> TagChip("Under review", colors.tertiaryContainer, colors.onTertiaryContainer)
        AttendanceOutcome.INCOMPLETE -> TagChip("Incomplete", colors.errorContainer, colors.onErrorContainer)
        else -> TagChip(outcome.label, colors.primaryContainer, colors.onSurface)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AttendeeCard(row: AttendeeRow, started: Boolean, checkpoint: Boolean, closed: Boolean, outcome: AttendanceOutcome?) {
    val spacing = ScpdTheme.spacing
    val colors = MaterialTheme.colorScheme
    // v3 attendee card: 14dp corners, 12/14dp padding, 6dp gaps, no outline.
    Surface(color = colors.surfaceContainerLowest, shape = RoundedCornerShape(14.dp), modifier = Modifier.testTag("attendee_row")) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(row.name, style = MaterialTheme.typography.titleSmall)
                    Text(row.studentId, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
                when {
                    !started -> TagChip("Booked", colors.secondaryContainer, colors.onSecondaryContainer, Icons.Rounded.CheckCircle)
                    outcome != null -> OutcomePill(outcome)
                }
            }
            if (started) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.space2), verticalArrangement = Arrangement.spacedBy(spacing.space1)) {
                    StageChip(row.arrival, "Arrival", closed)
                    if (checkpoint) StageChip(row.checkpoint, "Checkpoint", closed)
                }
            }
            row.flagged?.let { TagChip("Flagged: $it", colors.errorContainer, colors.onErrorContainer, Icons.Rounded.Flag) }
        }
    }
}

/** A stage chip. After check-in closes, a stage the server has not received shows as Awaiting sync, not Not scanned. */
@Composable
private fun StageChip(status: com.example.scpd_tracker.model.StageStatus, name: String, awaitingSync: Boolean) {
    if (awaitingSync && status == com.example.scpd_tracker.model.StageStatus.NOT_SCANNED) {
        TagChip("$name: Awaiting sync", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer, Icons.Rounded.HourglassTop)
    } else {
        StatusChip(status, "$name: ${status.label}")
    }
}

// ---- Attachments and delete ---------------------------------------------------------------------

/** "Delete draft" always asks first: a deleted draft cannot be brought back. */
@Composable
private fun DeleteDraftAction(onDelete: () -> Unit) {
    var confirm by rememberSaveable { mutableStateOf(false) }
    // Red outlined pill, the same style as Cancel event: destructive, but never a second filled primary.
    OutlinedButton(
        onClick = { confirm = true }, shape = PillShape, border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
        modifier = Modifier.fillMaxWidth().heightIn(min = ScpdTheme.spacing.buttonHeight).testTag("delete_draft"),
    ) { Text("Delete draft", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelLarge) }
    if (confirm) {
        ActionSheet("Delete this draft?", Icons.Rounded.Edit, { confirm = false }) {
            Text("The draft and its attachments are removed from your club's events. This can't be undone.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            PrimaryAction("Delete", modifier = Modifier.testTag("confirm_delete_draft")) { confirm = false; onDelete() }
            SecondaryAction("Keep draft") { confirm = false }
        }
    }
}

/** Event poster preview (as in the v3 Create event frame) with a picker for a PNG or JPG. */
@Composable
private fun PosterPicker(uri: String, label: String, enabled: Boolean, onPick: (String, String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val context = androidx.compose.ui.platform.LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("EVENT POSTER", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, uri) {
            value = if (uri.isBlank()) null else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { loadPreview(context, uri) }
        }
        Surface(color = colors.secondaryContainer, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
            val image = bitmap
            if (image != null) {
                androidx.compose.foundation.Image(image, "Event poster", contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        "No poster yet. Students see a drawn poster until you add one.", style = MaterialTheme.typography.bodySmall,
                        color = colors.onSecondaryContainer, textAlign = TextAlign.Center, modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
        AttachmentButton(if (uri.isBlank()) "Upload poster" else "Replace poster", label, enabled, arrayOf("image/png", "image/jpeg"), "poster", onPick)
    }
}

/** Outlined upload button and the picked file's label underneath. Uses the system file picker, so no storage permission. */
@Composable
private fun AttachmentButton(text: String, label: String, enabled: Boolean, types: Array<String>, tag: String, onPick: (String, String) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { picked ->
        if (picked != null) {
            // Keep read access after a restart, so a saved draft can still show the file.
            runCatching { context.contentResolver.takePersistableUriPermission(picked, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            onPick(picked.toString(), describeFile(context, picked))
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedButton(
            onClick = { launcher.launch(types) }, enabled = enabled, shape = PillShape,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("upload_$tag"),
        ) {
            Icon(Icons.Rounded.Upload, contentDescription = null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
        Text(
            label.ifBlank { if (types.contains("application/pdf")) "PNG, JPG or PDF" else "PNG or JPG" },
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** "venue-approval.pdf · 1.2 MB", or "poster.png · 1080 × 1350 · 1.2 MB" for an image. */
private fun describeFile(context: android.content.Context, uri: android.net.Uri): String {
    var name = uri.lastPathSegment ?: "file"
    var size = -1L
    context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME, android.provider.OpenableColumns.SIZE), null, null, null)?.use { c ->
        if (c.moveToFirst()) {
            c.getString(0)?.let { name = it }
            if (!c.isNull(1)) size = c.getLong(1)
        }
    }
    val dims = runCatching {
        val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, o) }
        if (o.outWidth > 0) "${o.outWidth} × ${o.outHeight}" else null
    }.getOrNull()
    val mb = if (size >= 0) String.format(java.util.Locale.UK, "%.1f MB", size / 1_048_576.0) else null
    return listOfNotNull(name, dims, mb).joinToString(", ")
}

/** A downsampled preview, so a large photo never loads at full size. */
private fun loadPreview(context: android.content.Context, uri: String): androidx.compose.ui.graphics.ImageBitmap? = runCatching {
    val u = android.net.Uri.parse(uri)
    val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(u)?.use { android.graphics.BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= 800) sample *= 2
    context.contentResolver.openInputStream(u)?.use {
        android.graphics.BitmapFactory.decodeStream(it, null, android.graphics.BitmapFactory.Options().apply { inSampleSize = sample })
    }?.asImageBitmap()
}.getOrNull()

