package com.example.scpd_tracker.ui.student.details

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.scpd_tracker.ScpdApplication
import com.example.scpd_tracker.domain.Policy
import com.example.scpd_tracker.model.BookingDecision
import com.example.scpd_tracker.model.BookingStatus
import com.example.scpd_tracker.model.Event
import com.example.scpd_tracker.model.EventState
import com.example.scpd_tracker.ui.components.*
import com.example.scpd_tracker.ui.scpdViewModel
import com.example.scpd_tracker.ui.student.ShellTopBar
import com.example.scpd_tracker.ui.theme.ScpdTheme

@Composable
internal fun EventDetailsRoute(onBack: () -> Unit, onCheckIn: (String) -> Unit, onMyEvents: () -> Unit) {
    val vm = scpdViewModel { c, s -> EventDetailsViewModel(c.events, c.bookings, c.network, c.clock, s) }
    val state by vm.state.collectAsStateWithLifecycle()
    val user by (LocalContext.current.applicationContext as ScpdApplication)
        .container.auth.currentUser.collectAsStateWithLifecycle()
    ShowMessages(vm.messages.messages)
    // The moment reminders become useful: ask for notifications once, after the first booking that succeeds.
    val notifications = rememberNotificationPermission()
    LaunchedEffect(state.result) {
        if (state.result is BookingOutcomeUi.Confirmed || state.result is BookingOutcomeUi.Waitlisted) {
            notifications.requestAfterFirstBooking()
        }
    }
    EventDetailsScreen(
        state = state, onBack = onBack, memberClubIds = user?.clubIds.orEmpty(),
        onBook = vm::openReview, onConfirm = vm::confirmBooking, onDismissReview = vm::dismissReview,
        onJoinWaitlist = vm::joinWaitlist, onDismissResult = vm::dismissResult,
        onCheckIn = { state.event?.let { onCheckIn(it.id) } }, onMyEvents = onMyEvents,
    )
}

/** Event details: the facts, what attendance needs, the rules, and one booking action pinned at the bottom. */
@Composable
internal fun EventDetailsScreen(
    state: EventDetailsUiState,
    onBack: () -> Unit,
    onBook: () -> Unit,
    onConfirm: () -> Unit,
    onDismissReview: () -> Unit,
    onJoinWaitlist: () -> Unit,
    onDismissResult: () -> Unit,
    onCheckIn: () -> Unit,
    onMyEvents: () -> Unit,
    memberClubIds: List<String> = emptyList(),
) {
    val spacing = ScpdTheme.spacing
    val type = MaterialTheme.typography
    val event = state.event
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        ShellTopBar("Event details", onBack)
        if (state.isOffline) OfflineBanner(body = "You're offline. Booking needs a connection.")
        if (event == null) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (state.loading) CircularProgressIndicator() else Text("This event is no longer available.", style = type.bodyLarge)
            }
            return@Column
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            ReadableWidth {
                Column(Modifier.padding(spacing.gutter), verticalArrangement = Arrangement.spacedBy(spacing.space4)) {
                    BookingStatusBanner(state, onDismissResult)
                    EventDetailsContent(event, memberClubIds)
                }
            }
        }
        BookingBar(state, onBook, onJoinWaitlist, onCheckIn, onMyEvents)
    }
    if (state.showReview) state.event?.let { ReviewBookingSheet(it, state.isSubmitting, onConfirm, onDismissReview) }
}


@Composable
private fun BookingStatusBanner(state: EventDetailsUiState, onDismiss: () -> Unit) {
    val booking = state.myBooking
    when {
        state.result is BookingOutcomeUi.Failed -> StatusBanner("Not booked", body = (state.result as BookingOutcomeUi.Failed).message, tone = BannerTone.Warning)
        booking?.status == BookingStatus.Booked -> StatusBanner("You're booked", body = "It's in My Events. Check in at the event.", tone = BannerTone.Success)
        booking?.status == BookingStatus.Waitlisted ->
            StatusBanner("You're #${booking.waitlistPosition} on the waitlist", body = "We'll book you automatically if a place opens.")
        booking?.status == BookingStatus.Cancelled && booking.cancelledByOrganiser ->
            StatusBanner("Event cancelled by the organiser", body = state.event?.cancelReason, tone = BannerTone.Warning)
    }
}

/**
 * The one event-details layout (Figma v3 frame "Event details", docs/ui-rules.md §6): poster, title and chips,
 * the info card, places, the scans card and the rules. Student details, Your booking and the committee's
 * read-only event all draw it, so the same event always looks the same.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EventDetailsContent(event: Event, memberClubIds: List<String> = emptyList(), showRules: Boolean = true) {
    val spacing = ScpdTheme.spacing
    val colors = MaterialTheme.colorScheme
    val ownClub = event.clubId in memberClubIds
    Column(verticalArrangement = Arrangement.spacedBy(spacing.space4)) {
        Box(Modifier.clip(MaterialTheme.shapes.large)) { EventPoster(event, featured = false) }
        Text(event.title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.space2), verticalArrangement = Arrangement.spacedBy(spacing.space2)) {
            EventTags(event.tags)
            if (event.pointsRequested && !ownClub) {
                TagChip("+${Policy.POINTS_PER_EVENT} pts", colors.secondaryContainer, colors.onSecondaryContainer, Icons.Rounded.Star)
            }
        }
        Surface(color = colors.surfaceContainerLowest, shape = MaterialTheme.shapes.large) {
            Column(Modifier.fillMaxWidth().padding(horizontal = spacing.space4, vertical = spacing.space2)) {
                InfoRow(Icons.Rounded.Groups, "ORGANISER", event.clubName)
                HorizontalDivider(color = colors.outlineVariant)
                InfoRow(Icons.Rounded.CalendarToday, "DATE & TIME", "${event.dateLabel} · ${event.timeLabel}")
                HorizontalDivider(color = colors.outlineVariant)
                InfoRow(Icons.Rounded.Place, "VENUE", event.venue)
                HorizontalDivider(color = colors.outlineVariant)
                InfoRow(Icons.Rounded.Description, "DESCRIPTION", event.description)
            }
        }
        if (event.capacity in 1..SEAT_GRID_MAX) PlacesCard(event)
        AttendanceRequirement(event)
        if (showRules) {
            if (ownClub || !event.pointsRequested) FactRow(Icons.Rounded.Star, eventPointsMessage(event, memberClubIds))
            FactRow(Icons.Rounded.EventBusy, "Cancel up to 2 hours before the start, so your place can go to someone else.")
            FactRow(Icons.Rounded.Email, "Questions? Contact the organiser at ${event.organiserContact}")
        }
    }
}

@Composable
private fun InfoRow(icon: ImageVector, label: String, value: String) {
    val spacing = ScpdTheme.spacing
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(vertical = spacing.space3).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(spacing.space3), verticalAlignment = Alignment.Top,
    ) {
        Box(Modifier.size(36.dp).background(colors.background, MaterialTheme.shapes.small), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, Modifier.size(20.dp), tint = colors.onSurfaceVariant)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall)
        }
    }
}

/** Shown before booking, as Part 1 promised: students see both scans before they commit (R3). */
@Composable
internal fun AttendanceRequirement(event: Event) {
    val colors = MaterialTheme.colorScheme
    val spacing = ScpdTheme.spacing
    Surface(color = colors.tertiaryContainer, shape = MaterialTheme.shapes.large, modifier = Modifier.testTag("attendance_requirement")) {
        Column(Modifier.fillMaxWidth().padding(spacing.space4), verticalArrangement = Arrangement.spacedBy(spacing.space2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.space2), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = colors.onTertiaryContainer)
                Text(
                    if (event.requiresCheckpoint) "Needs 2 scans" else "Needs 1 scan",
                    style = MaterialTheme.typography.titleMedium, color = colors.onTertiaryContainer,
                )
            }
            Text(
                if (event.requiresCheckpoint) "Scan the QR on arrival, then again at a short checkpoint near the end. Points need both."
                else "Scan the QR on the organiser's screen when you arrive.",
                style = MaterialTheme.typography.bodyMedium,
            )
            ScanTimeline(event, track = colors.surfaceContainerLowest)
            Text("QR scans save offline. Backup codes need internet.", style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Places as seats: navy taken, teal free, so "12 left" is visible at a glance. */
@Composable
private fun PlacesCard(event: Event) {
    val spacing = ScpdTheme.spacing
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.surfaceContainerLowest, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(spacing.space4), verticalArrangement = Arrangement.spacedBy(spacing.space3)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Places", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (event.isFull) "Full, waitlist open" else "${event.placesLeft} of ${event.capacity} left",
                    style = MaterialTheme.typography.titleSmall, color = colors.onSecondaryContainer, modifier = Modifier.testTag("places_left"),
                )
            }
            SeatGrid(event.bookedCount, event.capacity)
        }
    }
}

internal fun eventPointsMessage(event: Event, memberClubIds: List<String>): String = when {
    event.clubId in memberClubIds -> "Own-club attendance earns 0 s-CPD points, even when verified."
    !event.pointsRequested -> "This event does not award s-CPD points."
    else -> "Earn ${Policy.POINTS_PER_EVENT} s-CPD points once your attendance is verified."
}

@Composable
private fun FactRow(icon: ImageVector, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(ScpdTheme.spacing.space3), verticalAlignment = Alignment.Top) {
        Icon(icon, contentDescription = null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun BookingBar(
    state: EventDetailsUiState,
    onBook: () -> Unit,
    onJoinWaitlist: () -> Unit,
    onCheckIn: () -> Unit,
    onMyEvents: () -> Unit,
) {
    val event = state.event ?: return
    val booking = state.myBooking
    val decision = state.decision
    val holdsPlace = booking?.status == BookingStatus.Booked || booking?.status == BookingStatus.Waitlisted
    val supporting = state.blockedReason?.takeIf { !holdsPlace } ?: event.availability(booking?.status == BookingStatus.Booked)
    BottomActionBar(supporting = supporting, modifier = Modifier.testTag("booking_bar")) {
        when {
            booking?.status == BookingStatus.Booked && event.state == EventState.CheckInOpen -> {
                PrimaryAction("Check in", onClick = onCheckIn)
                SecondaryAction("My Events", onClick = onMyEvents)
            }
            booking?.status == BookingStatus.Booked -> {
                PrimaryAction("Booked", enabled = false) {}
                SecondaryAction("My Events", onClick = onMyEvents)
            }
            booking?.status == BookingStatus.Waitlisted -> PrimaryAction("Waitlisted #${booking.waitlistPosition}", enabled = false) {}
            decision is BookingDecision.Full ->
                PrimaryAction(if (state.isSubmitting) "Joining…" else "Join waitlist", enabled = !state.isSubmitting, onClick = onJoinWaitlist)
            decision == BookingDecision.Allowed ->
                PrimaryAction(if (state.isSubmitting) "Booking…" else "Book event", enabled = !state.isSubmitting, onClick = onBook)
            else -> PrimaryAction("Can't book", enabled = false) {}
        }
    }
}

@Composable
private fun ReviewBookingSheet(event: Event, submitting: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ActionSheet("Review booking", Icons.Rounded.ConfirmationNumber, { if (!submitting) onDismiss() }, mascot = com.example.scpd_tracker.R.drawable.gilbert) {
        Text("${event.title} · ${event.whenLabel}", style = MaterialTheme.typography.titleSmall)
        AttendanceRequirement(event)
        Text("You can cancel up to 2 hours before the start.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        PrimaryAction(if (submitting) "Booking…" else "Confirm booking", enabled = !submitting, onClick = onConfirm)
        SecondaryAction("Back", onClick = onDismiss)
    }
}
