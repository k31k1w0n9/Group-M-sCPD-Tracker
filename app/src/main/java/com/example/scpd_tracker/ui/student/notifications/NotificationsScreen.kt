package com.example.scpd_tracker.ui.student.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.testTag
import java.time.LocalTime
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.scpd_tracker.data.system.NotificationPreferences
import com.example.scpd_tracker.ui.components.ReadableWidth
import com.example.scpd_tracker.ui.components.SecondaryAction
import com.example.scpd_tracker.ui.components.rememberNotificationPermission
import com.example.scpd_tracker.ui.scpdViewModel
import com.example.scpd_tracker.ui.student.ShellTopBar
import com.example.scpd_tracker.ui.theme.ScpdTheme

@Composable
internal fun NotificationsRoute(onBack: () -> Unit, committee: Boolean = false) {
    val vm = scpdViewModel { c, _ -> NotificationsViewModel(c.notificationSettings) }
    val state by vm.state.collectAsStateWithLifecycle()
    // Asked only when the student taps the button below, never on opening the screen.
    val permission = rememberNotificationPermission()

    NotificationsScreen(
        settings = state,
        onBack = onBack,
        onEventReminders = { vm.eventReminders(it) },
        onStreakReminders = { vm.streakReminders(it) },
        onQuietHours = { vm.quietHours(it) },
        onQuietTimes = { start, end -> vm.quietTimes(start, end) },
        committee = committee,
        onReviewDecisions = { vm.reviewDecisions(it) },
        onCheckInReminders = { vm.checkInReminders(it) },
        notificationsBlocked = !permission.allowed,
        onAllowNotifications = permission.request,
    )
}

@Composable
internal fun NotificationsScreen(
    settings: NotificationPreferences,
    onBack: () -> Unit,
    onEventReminders: (Boolean) -> Unit,
    onStreakReminders: (Boolean) -> Unit,
    onQuietHours: (Boolean) -> Unit,
    onQuietTimes: (LocalTime, LocalTime) -> Unit = { _, _ -> },
    /** The committee side shows its own two alerts in the same layout. */
    committee: Boolean = false,
    onReviewDecisions: (Boolean) -> Unit = {},
    onCheckInReminders: (Boolean) -> Unit = {},
    notificationsBlocked: Boolean = false,
    onAllowNotifications: () -> Unit = {},
) {
    val spacing = ScpdTheme.spacing
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography

    Column(Modifier.fillMaxSize().background(colors.background)) {
        ShellTopBar("Notifications", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            ReadableWidth {
                // Figma v3 frame 48: heading and one line, then two compact cards of switch rows.
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = spacing.gutter, vertical = spacing.space5),
                    verticalArrangement = Arrangement.spacedBy(spacing.space4),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.space1)) {
                        Text(
                            "Reminders, on your terms",
                            Modifier.semantics { heading() },
                            style = type.headlineSmall,
                            color = colors.onBackground,
                        )
                        Text(
                            "Choose notifications for this device.",
                            style = type.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    if (notificationsBlocked) {
                        Surface(color = colors.secondaryContainer, shape = MaterialTheme.shapes.large) {
                            Column(Modifier.fillMaxWidth().padding(spacing.space4), verticalArrangement = Arrangement.spacedBy(spacing.space3)) {
                                Text("Notifications are off for s-CPD", style = type.titleMedium, color = colors.onSecondaryContainer)
                                Text(
                                    if (committee) "Your alerts below won't appear until you allow them. Events always shows the latest review status."
                                    else "Your reminders below won't appear until you allow them. My Events always shows the same updates.",
                                    style = type.bodyMedium, color = colors.onSecondaryContainer,
                                )
                                SecondaryAction("Allow notifications", onClick = onAllowNotifications)
                            }
                        }
                    }
                    Surface(color = colors.surfaceContainerLowest, shape = MaterialTheme.shapes.large) {
                        Column(Modifier.fillMaxWidth().padding(spacing.space4)) {
                            if (committee) {
                                NotificationSwitchRow(
                                    "Review decisions", "When the s-CPD office approves, asks for changes to or rejects your club's event.",
                                    Icons.Rounded.NotificationsNone, settings.reviewDecisions, onReviewDecisions,
                                )
                                HorizontalDivider(Modifier.padding(vertical = spacing.space3), color = colors.outlineVariant)
                                NotificationSwitchRow(
                                    "Check-in reminders", "An hour before your club's event, a reminder to open check-in.",
                                    Icons.Rounded.AccessTime, settings.checkInReminders, onCheckInReminders,
                                )
                            } else {
                                NotificationSwitchRow(
                                    "Event reminders", "Get a reminder before your booked events.",
                                    Icons.Rounded.NotificationsNone, settings.eventReminders, onEventReminders,
                                )
                                HorizontalDivider(Modifier.padding(vertical = spacing.space3), color = colors.outlineVariant)
                                NotificationSwitchRow(
                                    "Streak reminders", "A weekly reminder to find an eligible event.",
                                    Icons.Rounded.Insights, settings.streakReminders, onStreakReminders,
                                )
                            }
                        }
                    }
                    Surface(color = colors.surfaceContainerLowest, shape = MaterialTheme.shapes.large) {
                        Column(Modifier.fillMaxWidth().padding(spacing.space4)) {
                            NotificationSwitchRow(
                                "Quiet hours", if (committee) "Hold review alerts and check-in reminders during your downtime." else "Pause event and streak reminders during your downtime.",
                                Icons.Rounded.NightsStay, settings.quietHours, onQuietHours,
                            )
                            HorizontalDivider(Modifier.padding(vertical = spacing.space3), color = colors.outlineVariant)
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(spacing.space3),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(Icons.Rounded.AccessTime, contentDescription = null, tint = colors.primary)
                                Column {
                                    Text("${settings.quietStart.format(HourMinute)}-${settings.quietEnd.format(HourMinute)}", style = type.titleMedium)
                                    Text("Every day · Malaysia time (MYT)", style = type.bodySmall, color = colors.onSurfaceVariant)
                                }
                            }
                            Spacer(Modifier.height(spacing.space3))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.space3)) {
                                QuietTimeField("Starts", settings.quietStart, settings.quietHours, "quiet_start", Modifier.weight(1f)) { onQuietTimes(it, settings.quietEnd) }
                                QuietTimeField("Ends", settings.quietEnd, settings.quietHours, "quiet_end", Modifier.weight(1f)) { onQuietTimes(settings.quietStart, it) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationSwitchRow(
    title: String,
    description: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val spacing = ScpdTheme.spacing
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.space3), verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.space1)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.space2)) {
                Icon(icon, contentDescription = null, Modifier.size(18.dp), tint = colors.primary)
                Text(title, style = type.titleSmall, color = colors.onSurface)
            }
            Text(description, style = type.bodySmall, color = colors.onSurfaceVariant)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(spacing.space1)) {
            Switch(
                modifier = Modifier.semantics { contentDescription = title },
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = colors.secondary,
                    checkedThumbColor = Color.White,
                    uncheckedTrackColor = colors.outlineVariant,
                    uncheckedThumbColor = Color.White,
                ),
            )
            Text(if (checked) "On" else "Off", style = type.labelSmall, color = colors.onSurface)
        }
    }
}

private val HourMinute = java.time.format.DateTimeFormatter.ofPattern("HH:mm")

/** A quiet-hours edge: tap to pick a time on the 24-hour clock. */
@OptIn(ExperimentalMaterial3Api::class)
@androidx.compose.runtime.Composable
private fun QuietTimeField(label: String, value: LocalTime, enabled: Boolean, tag: String, modifier: Modifier, onPick: (LocalTime) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(
        onClick = { open = true }, enabled = enabled, shape = MaterialTheme.shapes.medium,
        modifier = modifier.heightIn(min = 56.dp).testTag(tag),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Text(label, style = MaterialTheme.typography.labelSmall)
            Text(value.format(HourMinute), style = MaterialTheme.typography.bodyLarge)
        }
    }
    if (open) {
        val state = rememberTimePickerState(initialHour = value.hour, initialMinute = value.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { open = false },
            confirmButton = { TextButton(onClick = { onPick(LocalTime.of(state.hour, state.minute)); open = false }) { Text("Done") } },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Cancel") } },
            title = { Text(if (label == "Starts") "Quiet hours start" else "Quiet hours end") },
            text = { TimePicker(state) },
        )
    }
}
