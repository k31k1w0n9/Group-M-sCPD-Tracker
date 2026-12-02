package com.example.scpd_tracker.ui.components

import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.border
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.scpd_tracker.R
import com.example.scpd_tracker.ui.theme.PillShape
import com.example.scpd_tracker.ui.theme.ScpdTheme

@Composable
internal fun BrandIdentities(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 41.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Logo artwork keeps its exported aspect ratio; only the row around it is flexible.
        Image(painterResource(R.drawable.university_logo), "University of Nottingham", Modifier.size(96.dp, 35.dp))
        Image(painterResource(R.drawable.scpd_logo), "s-CPD", Modifier.size(112.dp, 41.dp))
    }
}

/**
 * Campus photo with the brand overlay. It always fills its parent (audit 1.2) and paints the hero
 * colour first, so white text stays readable if the photo has not drawn yet (audit 3.5).
 */
@Composable
internal fun CampusBackground(modifier: Modifier = Modifier, home: Boolean = false, compact: Boolean = false, committee: Boolean = false) {
    Box(modifier.background(ScpdTheme.colors.heroBackground).clipToBounds()) {
        Image(
            painterResource(if (home) R.drawable.home_campus else if (committee) R.drawable.committee_campus else R.drawable.campus),
            null,
            Modifier.matchParentSize(),
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
        )
        Image(
            painterResource(if (home) R.drawable.home_overlay else if (compact) R.drawable.committee_overlay else R.drawable.role_overlay),
            null,
            Modifier.matchParentSize(),
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
        )
    }
}

@Composable
internal fun PrimaryAction(
    label: String,
    enabled: Boolean = true,
    teal: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val spacing = ScpdTheme.spacing
    val colors = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().heightIn(min = spacing.buttonHeight),
        shape = PillShape,
        contentPadding = PaddingValues(horizontal = spacing.space5, vertical = spacing.space3),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (teal) colors.secondary else colors.primary,
            contentColor = if (teal) colors.onSecondary else colors.onPrimary,
            disabledContainerColor = colors.outlineVariant,
            disabledContentColor = colors.onSurfaceVariant,
        ),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun SecondaryAction(label: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().heightIn(min = ScpdTheme.spacing.buttonHeight),
        shape = PillShape,
        border = BorderStroke(1.dp, if (enabled) colors.primary else colors.outlineVariant),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = colors.surfaceContainerLowest, contentColor = colors.primary),
    ) {
        // Same weight as the primary label so the secondary action never reads as disabled (audit 3.9).
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

/** 48dp back button with a real, auto-mirrored icon instead of a "←" text glyph (audit 2.7). */
@Composable
internal fun BackButton(onBack: () -> Unit, tint: Color = MaterialTheme.colorScheme.onSurface) {
    IconButton(onClick = onBack) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tint)
    }
}

@Composable
internal fun CompactHeader(title: String, onBack: () -> Unit, subtitle: String? = null) {
    val spacing = ScpdTheme.spacing
    Row(
        Modifier.fillMaxWidth().heightIn(min = 62.dp).padding(horizontal = spacing.space3),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.space2),
    ) {
        BackButton(onBack)
        Column(Modifier.weight(1f)) {
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Status or interest chip on a solid container token (no opacity tints, audit 2.5). */
@Composable
internal fun TagChip(
    label: String,
    container: Color,
    content: Color,
    icon: ImageVector? = null,
) {
    val spacing = ScpdTheme.spacing
    Surface(color = container, contentColor = content, shape = PillShape) {
        Row(
            Modifier.heightIn(min = 28.dp).padding(horizontal = spacing.space3, vertical = spacing.space1),
            horizontalArrangement = Arrangement.spacedBy(spacing.space1),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) Icon(icon, contentDescription = null, Modifier.size(14.dp))
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

/**
 * Placement rule for actions:
 * - A screen has at most one primary action, and it lives here, pinned to the bottom of the viewport.
 * - Secondary actions for the same task stack below the primary one in this bar.
 * - Forms (sign-in, role picker) end with their actions, so the actions still sit at the bottom of the form.
 * - Contextual actions that belong to one piece of content (Clear search in an empty state) stay with
 *   that content and are never filled primary buttons.
 */
@Composable
internal fun BottomActionBar(
    modifier: Modifier = Modifier,
    supporting: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val spacing = ScpdTheme.spacing
    val colors = MaterialTheme.colorScheme
    // Pinned above the system navigation bar on screens without the tab bar, so the last action is never covered.
    Surface(modifier.fillMaxWidth(), color = colors.surfaceContainerLowest) {
        Column(Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = colors.outlineVariant)
            ReadableWidth {
                Column(
                    Modifier.padding(horizontal = spacing.gutter, vertical = spacing.space3),
                    verticalArrangement = Arrangement.spacedBy(spacing.space2),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (supporting != null) {
                        Text(
                            supporting, Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant, textAlign = TextAlign.Center,
                        )
                    }
                    content()
                }
            }
        }
    }
}

internal enum class BannerTone { Info, Success, Warning, Neutral }

/**
 * Inline status that stays on the screen it describes. Used instead of pop-up dialogs for errors,
 * confirmations of completed actions and persistent states such as "You're booked".
 */
@Composable
internal fun StatusBanner(
    title: String, modifier: Modifier = Modifier, body: String? = null, tone: BannerTone = BannerTone.Info, icon: ImageVector? = null,
) {
    val spacing = ScpdTheme.spacing
    val colors = MaterialTheme.colorScheme
    val (container, iconTint, toneIcon) = when (tone) {
        BannerTone.Info -> Triple(colors.secondaryContainer, colors.onSecondaryContainer, Icons.Rounded.Info)
        BannerTone.Success -> Triple(colors.secondaryContainer, colors.onSecondaryContainer, Icons.Rounded.CheckCircle)
        BannerTone.Warning -> Triple(colors.tertiaryContainer, colors.onTertiaryContainer, Icons.Rounded.WarningAmber)
        BannerTone.Neutral -> Triple(colors.surfaceContainerLowest, colors.onSurface, Icons.Rounded.Lock)
    }
    Surface(
        modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        color = container, contentColor = colors.onSurface, shape = MaterialTheme.shapes.large,
    ) {
        Row(
            Modifier.padding(spacing.space4),
            horizontalArrangement = Arrangement.spacedBy(spacing.space3),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(icon ?: toneIcon, contentDescription = null, Modifier.size(22.dp), tint = iconTint)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.space1)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                if (body != null) Text(body, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** A tappable settings-style row (48dp+). Replaces buttons stacked inside modal sheets. */
@Composable
internal fun ActionRow(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    supporting: String? = null,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    val spacing = ScpdTheme.spacing
    Surface(onClick = onClick, color = MaterialTheme.colorScheme.surfaceContainerLowest, shape = MaterialTheme.shapes.large) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = spacing.space4, vertical = spacing.space3),
            horizontalArrangement = Arrangement.spacedBy(spacing.space3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = tint)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = tint)
                if (supporting != null) {
                    Text(supporting, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = ScpdTheme.colors.textTertiary)
        }
    }
}

/** Centres content and caps its width on tablets and in landscape (audit 4.8). */
@Composable
internal fun ReadableWidth(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = ScpdTheme.spacing.maxContentWidth).fillMaxWidth(), content = content)
    }
}

/**
 * Identity card used by the student Profile and the committee Account: a 76dp initials avatar with a 2dp border sits
 * half above the card, and [content] (name, details, chips) is centred underneath.
 */
@Composable
internal fun IdentityCard(
    initials: String,
    modifier: Modifier = Modifier,
    avatarTag: String = "profile_avatar",
    content: @Composable ColumnScope.() -> Unit,
) {
    val spacing = ScpdTheme.spacing
    val colors = MaterialTheme.colorScheme
    val avatarSize = 76.dp
    val avatarRadius = avatarSize / 2
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        // The caller's modifier (its test tag) goes on the card itself, after the room left for the avatar.
        Surface(Modifier.fillMaxWidth().padding(top = avatarRadius).then(modifier), color = colors.surfaceContainerLowest, shape = MaterialTheme.shapes.large) {
            Column(
                Modifier.padding(horizontal = spacing.space4).padding(top = avatarRadius + spacing.space3, bottom = spacing.space4),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing.space2),
                content = content,
            )
        }
        Box(
            Modifier.size(avatarSize).background(colors.secondaryContainer, CircleShape)
                .border(2.dp, colors.outlineVariant, CircleShape).testTag(avatarTag),
            contentAlignment = Alignment.Center,
        ) {
            Text(initials, style = MaterialTheme.typography.titleLarge, color = colors.onSecondaryContainer)
        }
    }
}

/**
 * Sign-out confirmation for both sides (Figma frames 51 and 54). Scans still on the phone show as a warning
 * banner inside the sheet, not as a separate dialog.
 */
@Composable
internal fun SignOutSheet(pendingScans: Int, onConfirm: () -> Unit, onDismiss: () -> Unit, savedNote: String = "Your bookings and progress stay saved.") {
    ActionSheet("Sign out of s-CPD?", Icons.AutoMirrored.Rounded.Logout, onDismiss) {
        if (pendingScans > 0) {
            StatusBanner(
                "Check-ins not synced yet", tone = BannerTone.Warning,
                body = "$pendingScans check-in${if (pendingScans == 1) " is" else "s are"} saved on this phone only. " +
                    "Signing out now loses them and they earn no points. Reconnect first to upload them.",
            )
        } else {
            Text(savedNote, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        PrimaryAction("Sign out", onClick = onConfirm)
        SecondaryAction("Cancel", onClick = onDismiss)
    }
}

/**
 * The one bottom-sheet layout (docs/ui-rules.md §4): drag handle, a title row with an icon and an optional
 * Gilbert on the right, then [content] (facts and buttons). Same padding everywhere, no spacer rows, and the
 * sheet is only as tall as its content.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ActionSheet(
    title: String,
    icon: ImageVector,
    onDismiss: () -> Unit,
    mascot: Int? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val spacing = ScpdTheme.spacing
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        ReadableWidth {
            Column(
                Modifier.padding(start = spacing.gutter, end = spacing.gutter, top = spacing.space2, bottom = spacing.space6),
                verticalArrangement = Arrangement.spacedBy(spacing.space3),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.space2)) {
                    Icon(icon, contentDescription = null)
                    Text(title, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
                    if (mascot != null) Image(painterResource(mascot), null, Modifier.size(48.dp))
                }
                content()
            }
        }
    }
}

/** Pill segmented control (My Events, committee Events), as Figma "Segmented tabs": grey track, white selected pill, 48dp targets. */
@Composable
internal fun SegmentedTabs(labels: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(modifier.fillMaxWidth().clip(CircleShape).background(colors.outlineVariant).padding(4.dp)) {
        labels.forEachIndexed { i, label ->
            val isSelected = i == selected
            Surface(
                onClick = { onSelect(i) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).semantics { this.selected = isSelected },
                color = if (isSelected) colors.surfaceContainerLowest else colors.outlineVariant,
                contentColor = if (isSelected) colors.onSurface else colors.onSurfaceVariant,
                shape = CircleShape,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        label, style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (isSelected) androidx.compose.ui.text.font.FontWeight.SemiBold else androidx.compose.ui.text.font.FontWeight.Medium,
                        ),
                    )
                }
            }
        }
    }
}
