package com.example.scpd_tracker.ui.student.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Interests
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.example.scpd_tracker.ui.theme.ScpdPalette
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.scpd_tracker.BuildConfig
import com.example.scpd_tracker.model.Stage
import com.example.scpd_tracker.ui.components.*
import com.example.scpd_tracker.ui.debug.DebugMenu
import com.example.scpd_tracker.ui.scpdViewModel
import com.example.scpd_tracker.ui.student.progress.ProgressUiState
import com.example.scpd_tracker.ui.student.progress.ProgressViewModel
import com.example.scpd_tracker.ui.student.progress.StreakCard
import com.example.scpd_tracker.ui.theme.ScpdTheme

@Composable
internal fun ProfileRoute(
    onEditInterests: () -> Unit,
    onNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    onHistory: () -> Unit,
    onCheckIn: (String) -> Unit,
    onSignOut: () -> Unit,
) {
    val vm = scpdViewModel { c, _ -> ProfileViewModel(c.auth, c.attendance, c.bookings, c.events) }
    val progressVm = scpdViewModel { c, _ -> ProgressViewModel(c.attendance, c.progress, c.events, c.auth, c.clock) }
    val state by vm.state.collectAsStateWithLifecycle()
    val progress by progressVm.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.signOutConfirmed) { if (state.signOutConfirmed) onSignOut() }
    ProfileScreen(
        state = state,
        progress = progress,
        onEditInterests = onEditInterests,
        onNotifications = onNotifications,
        onSignOut = vm::requestSignOut,
        onConfirmSignOut = vm::confirmSignOut,
        onDismissSignOut = vm::dismissSignOut,
        onOpenSettings = onOpenSettings,
        onHistory = onHistory,
        onCheckIn = onCheckIn,
    )
}

@Composable
internal fun ProfileScreen(
    state: ProfileUiState,
    progress: ProgressUiState,
    onEditInterests: () -> Unit,
    onNotifications: () -> Unit,
    onSignOut: () -> Unit,
    onConfirmSignOut: () -> Unit,
    onDismissSignOut: () -> Unit,
    onOpenSettings: () -> Unit,
    onHistory: () -> Unit,
    onCheckIn: (String) -> Unit,
) {
    val spacing = ScpdTheme.spacing
    val colors = MaterialTheme.colorScheme
    var showDebug by remember { mutableStateOf(false) }
    CampusTabScaffold(
        title = "Profile",
        subtitle = "${progress.total}/${progress.milestone} verified points" + if (state.checkIn != null) ", live event now" else "",
        mascot = CampusMascot.Profile,
    ) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            ReadableWidth {
                Column(
                    Modifier.padding(horizontal = spacing.gutter, vertical = spacing.space4),
                    verticalArrangement = Arrangement.spacedBy(spacing.space4),
                ) {
                    ProfileIdentity(state)
                    ProfileStreakCard(progress.streakWeeks, progress.recentWeeks, onHistory)
                    state.checkIn?.let { checkIn ->
                        ProfileCheckInCard(checkIn) { onCheckIn(checkIn.event.id) }
                    }
                    // Figma frame 25: one Account card of plain rows with an outward arrow, dividers between them.
                    Surface(color = colors.surfaceContainerLowest, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth().testTag("profile_account_card")) {
                        Column(Modifier.padding(horizontal = spacing.space4, vertical = spacing.space4)) {
                            Text("Account", Modifier.semantics { heading() }.padding(bottom = spacing.space2), style = MaterialTheme.typography.titleMedium)
                            AccountLink("Privacy & settings", onOpenSettings)
                            HorizontalDivider(color = colors.outlineVariant)
                            AccountLink("Notifications", onNotifications)
                            HorizontalDivider(color = colors.outlineVariant)
                            AccountLink("Interests", onEditInterests)
                            if (state.email.isNotBlank()) {
                                HorizontalDivider(color = colors.outlineVariant)
                                Text("Signed in as ${state.email}", Modifier.padding(top = 12.dp), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            }
                        }
                    }
                    // Same outlined Sign out button as the committee Account; the sheet warns about unsynced scans.
                    SecondaryAction("Sign out", Modifier.testTag("sign_out"), onClick = onSignOut)
                    if (BuildConfig.DEBUG) ActionRow("Developer menu", Icons.Rounded.BugReport, { showDebug = true }, supporting = "Debug builds only")
                }
            }
        }
    }
    state.signOutWarning?.let { pending -> SignOutSheet(pendingScans = pending, onConfirm = onConfirmSignOut, onDismiss = onDismissSignOut) }
    if (showDebug) DebugMenu(onDismiss = { showDebug = false })
}

@Composable
private fun ProfileIdentity(state: ProfileUiState) {
    val colors = MaterialTheme.colorScheme
    IdentityCard(state.initials, Modifier.testTag("profile_identity_card")) {
        Text(state.name, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        if (state.studentId.isNotBlank()) {
            Text("Student ID: ${state.studentId}", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            TagChip("Account verified", colors.secondaryContainer, colors.onSecondaryContainer, Icons.Rounded.VerifiedUser)
        }
    }
}

/** A plain Account row with an outward arrow (Figma frame 25), at least 48dp tall. */
@Composable
private fun AccountLink(title: String, onClick: () -> Unit, tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface, supporting: String? = null) {
    Column(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onClick).padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = tint)
            Icon(Icons.Rounded.NorthEast, contentDescription = null, Modifier.size(14.dp), tint = tint)
        }
        if (supporting != null) Text(supporting, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** The Profile streak card from Figma frame 25: count with Gilbert, this week's chip, five week dots and the rule. */
@Composable
private fun ProfileStreakCard(streak: Int, weeks: List<Boolean>, onHistory: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val thisWeek = weeks.lastOrNull() == true
    Surface(color = colors.surfaceContainerLowest, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth().testTag("profile_streak")) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Weekly streak", Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                Row(
                    Modifier.heightIn(min = 48.dp).clickable(onClick = onHistory).padding(start = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("Attendance history", style = MaterialTheme.typography.labelLarge, color = colors.onSurface)
                    Icon(Icons.Rounded.NorthEast, contentDescription = null, Modifier.size(14.dp))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GilbertSprite(Modifier.size(72.dp), scale = 3.9434f, x = -0.0094f, y = -2.0283f)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("$streak", style = MaterialTheme.typography.displaySmall)
                        Text(if (streak == 1) "week streak" else "weeks streak", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 6.dp))
                    }
                    if (thisWeek) TagChip("This week: verified", colors.secondaryContainer, colors.onSecondaryContainer)
                    else TagChip("This week: not yet", colors.tertiaryContainer, colors.onTertiaryContainer)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                weeks.forEachIndexed { index, verified ->
                    val ago = weeks.size - 1 - index
                    val current = ago == 0
                    val spoken = when (ago) { 0 -> "This week"; 1 -> "1 week ago"; else -> "$ago weeks ago" }
                    val state = when { verified -> "verified"; current -> "still open"; else -> "no verified event" }
                    Column(
                        Modifier.clearAndSetSemantics { contentDescription = "$spoken: $state" },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val (fill, mark) = when {
                            verified -> ScpdPalette.Teal500 to "✓"
                            current -> ScpdPalette.Gold500 to "…"
                            else -> ScpdPalette.Navy100 to "–"
                        }
                        Box(Modifier.size(36.dp).background(fill, CircleShape), contentAlignment = Alignment.Center) {
                            Text(mark, style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
                        }
                        Text(
                            "Wk ${if (ago == 0) "0" else "-$ago"}", style = MaterialTheme.typography.labelSmall,
                            color = when { current -> colors.onSurface; verified -> colors.onSecondaryContainer; else -> colors.onSurfaceVariant },
                        )
                    }
                }
            }
            Text("One eligible event per week extends your streak.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}

/** Figma frame 25 check-in card: teal outline, QR tile, the event, what to do now and the scan button. */
@Composable
private fun ProfileCheckInCard(checkIn: ProfileCheckIn, onOpen: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val checkpoint = checkIn.stage == Stage.Checkpoint
    val event = checkIn.event
    Surface(
        Modifier.fillMaxWidth().testTag("profile_check_in"), color = colors.secondaryContainer, shape = MaterialTheme.shapes.large,
        border = androidx.compose.foundation.BorderStroke(1.dp, ScpdPalette.Teal500),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                Box(Modifier.size(44.dp).background(colors.surfaceContainerLowest, MaterialTheme.shapes.medium), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = colors.onSecondaryContainer)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(event.title, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                    Text(if (checkpoint) "Checkpoint open" else "Arrival check-in open", style = MaterialTheme.typography.labelLarge, color = colors.onSecondaryContainer)
                    Text("${event.dateLabel}, ${event.timeLabel}, ${event.venue}", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    if (checkpoint) checkIn.arrival?.let { Text("Arrival ${it.label.lowercase()}, open until ${event.end.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))}", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant) }
                }
            }
            PrimaryAction(if (checkpoint) "Scan checkpoint" else "Scan arrival QR", onClick = onOpen)
            Text(
                if (checkpoint) "Complete this scan before the checkpoint closes." else "Scan the QR on the organiser's screen.",
                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
            )
        }
    }
}
