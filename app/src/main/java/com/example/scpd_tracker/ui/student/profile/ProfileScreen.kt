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
    onSignOut: () -> Unit,
) {
    val vm = scpdViewModel { c, _ -> ProfileViewModel(c.auth, c.attendance, c.bookings, c.events) }
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.signOutConfirmed) { if (state.signOutConfirmed) onSignOut() }
    ProfileScreen(
        state = state,
        onEditInterests = onEditInterests,
        onNotifications = onNotifications,
        onSignOut = vm::requestSignOut,
        onConfirmSignOut = vm::confirmSignOut,
        onDismissSignOut = vm::dismissSignOut,
        onOpenSettings = onOpenSettings,
    )
}

@Composable
internal fun ProfileScreen(
    state: ProfileUiState,
    onEditInterests: () -> Unit,
    onNotifications: () -> Unit,
    onSignOut: () -> Unit,
    onConfirmSignOut: () -> Unit,
    onDismissSignOut: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val spacing = ScpdTheme.spacing
    val colors = MaterialTheme.colorScheme
    var showDebug by remember { mutableStateOf(false) }
    CampusTabScaffold(
        title = "Profile",
        // Points, streak and check-in live on Progress, Home and My Events; Profile is the person and their settings.
        subtitle = "Main character. Aura: immaculate.",
        mascot = CampusMascot.Profile,
    ) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            ReadableWidth {
                Column(
                    Modifier.padding(horizontal = spacing.gutter, vertical = spacing.space4),
                    verticalArrangement = Arrangement.spacedBy(spacing.space4),
                ) {
                    ProfileIdentity(state)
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
