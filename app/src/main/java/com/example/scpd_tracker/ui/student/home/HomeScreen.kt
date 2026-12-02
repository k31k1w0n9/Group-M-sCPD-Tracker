package com.example.scpd_tracker.ui.student.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import com.example.scpd_tracker.R
import com.example.scpd_tracker.model.Event
import com.example.scpd_tracker.ui.components.*
import com.example.scpd_tracker.ui.theme.PillShape
import com.example.scpd_tracker.ui.theme.ScpdTheme

/** Home (ranked for the student) and Explore (every upcoming event). Stateless: it renders [state] only. */
@Composable
internal fun HomeScreen(
    state: HomeUiState,
    onQuery: (String) -> Unit,
    onFilter: (String) -> Unit,
    onClearSearch: () -> Unit,
    onOpenEvent: (String) -> Unit,
    onCheckIn: (String) -> Unit,
    onProgress: () -> Unit,
    onSeeAll: () -> Unit,
    onResetFilters: () -> Unit = {},
    onRecommended: () -> Unit = {},
    onSavedBookings: () -> Unit = {},
) {
    val spacing = ScpdTheme.spacing
    val listState = rememberLazyListState()
    val title = if (state.browsing) "Explore" else "Home"
    CampusTabScaffold(
        title = title,
        expandedTitle = if (state.browsing) title else if (state.greetingName.isBlank()) "Hello!" else "Hello, ${state.greetingName}!",
        subtitle = if (state.browsing) "Side quests unlocked. Touch grass." else "Touch grass, earn points. Aura +3.",
        search = { HeroSearch(state.query, onQuery) },
    ) {
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize().testTag("home_list")) {
            if (state.isOffline && !state.browsing) item { OfflineBanner(body = "You're offline. Showing saved events; booking needs a connection.") }
            item {
                ReadableWidth {
                    Column(
                        Modifier.padding(horizontal = spacing.gutter, vertical = spacing.space4),
                        verticalArrangement = Arrangement.spacedBy(spacing.space4),
                    ) {
                        if (!state.browsing) state.happeningNow?.let { HappeningNowCard(it) { onCheckIn(it.id) } }
                        if (!state.browsing) ProgressStrip(state.points, state.streakWeeks, onProgress)
                        if (state.browsing && state.isOffline) ExploreOffline(state.cards.isEmpty(), state.savedBooking, onSavedBookings)
                        if (state.browsing) {
                            Row(
                                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(spacing.space2),
                            ) {
                                state.filters.forEach { label -> HomeFilter(label, state.isSelected(label)) { onFilter(label) } }
                            }
                        }
                        if (state.showFeatured) {
                            state.featured?.let { featured ->
                                Column(verticalArrangement = Arrangement.spacedBy(spacing.space3)) {
                                    SectionHeading("Featured")
                                    FeaturedCard(featured) { onOpenEvent(featured.event.id) }
                                }
                            }
                        }
                        SectionHeading(state.sectionTitle, onSeeAll = if (state.browsing) null else onSeeAll)
                        if (state.query.isNotBlank()) {
                            Text(
                                "${state.cards.size} results for “${state.query}”",
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (!state.isLoading && state.cards.isEmpty() && !state.showFeatured && !(state.browsing && state.isOffline)) {
                            if (state.query.isNotBlank() || state.selected.isNotEmpty()) {
                                NoResults(state.selected.isNotEmpty(), state.query.isNotBlank(), onResetFilters, onClearSearch, onRecommended)
                            } else {
                                NoEvents()
                            }
                        }
                    }
                }
            }
            items(state.cards, key = { it.event.id }) { card ->
                ReadableWidth {
                    Box(Modifier.padding(start = spacing.gutter, end = spacing.gutter, bottom = spacing.space4)) {
                        // Home's recommendations are a date timeline for every chip; Explore and search keep the poster cards.
                        if (state.recommended) ComingUpRow(card) { onOpenEvent(card.event.id) }
                        else EventCard(card) { onOpenEvent(card.event.id) }
                    }
                }
            }
        }
    }
}

/** The one thing a booked student needs on event day, one tap from Home. */
@Composable
private fun HappeningNowCard(event: Event, onCheckIn: () -> Unit) {
    val spacing = ScpdTheme.spacing
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.secondaryContainer, shape = MaterialTheme.shapes.large, modifier = Modifier.testTag("happening_now")) {
        Column(Modifier.fillMaxWidth().padding(spacing.space4), verticalArrangement = Arrangement.spacedBy(spacing.space2)) {
            TagChip("Happening now", colors.surfaceContainerLowest, colors.onSecondaryContainer, Icons.Rounded.QrCodeScanner)
            Text(event.title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${event.timeLabel}, ${event.venue}", style = MaterialTheme.typography.bodyMedium)
            Text(
                if (event.requiresCheckpoint) "Scan on arrival, then again at the checkpoint." else "Scan the QR on the organiser's screen.",
                style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
            )
            ScanTimeline(event, arrival = com.example.scpd_tracker.model.StageStatus.NOT_SCANNED, track = colors.surfaceContainerLowest)
            PrimaryAction("Check in", onClick = onCheckIn)
        }
    }
}

/** Points and streak at a glance; the whole row opens Progress. */
@Composable
private fun ProgressStrip(points: Int, streakWeeks: Int, onClick: () -> Unit) {
    val spacing = ScpdTheme.spacing
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick, color = colors.surfaceContainerLowest, shape = MaterialTheme.shapes.large,
        modifier = Modifier.summary("$points s-CPD points, $streakWeeks-week streak. Open progress."),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = spacing.space4, vertical = spacing.space3),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.space3),
        ) {
            Icon(Icons.Rounded.Star, contentDescription = null, tint = colors.onTertiaryContainer)
            Text("$points points", style = MaterialTheme.typography.titleSmall)
            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = colors.onSecondaryContainer)
            Text(if (streakWeeks == 1) "1-week streak" else "$streakWeeks-week streak", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = ScpdTheme.colors.textTertiary)
        }
    }
}


@Composable
private fun NoEvents() {
    val spacing = ScpdTheme.spacing
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(spacing.space6), verticalArrangement = Arrangement.spacedBy(spacing.space3)) {
            Text("No events yet", style = MaterialTheme.typography.titleLarge)
            Text(
                "New events appear here once the s-CPD office approves them.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Figma v3 Explore, no results: Gilbert thinking, then the two ways out and a link to the recommendations. */
@Composable
private fun NoResults(filtered: Boolean, searching: Boolean, onReset: () -> Unit, onClear: () -> Unit, onRecommended: () -> Unit) {
    val spacing = ScpdTheme.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.space3), modifier = Modifier.testTag("no_results")) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest, shape = MaterialTheme.shapes.large) {
            Column(
                Modifier.fillMaxWidth().padding(spacing.space5),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing.space2),
            ) {
                Image(painterResource(R.drawable.gilbert_search), null, Modifier.size(96.dp))
                Text("A little too specific?", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                Text(
                    if (filtered) "No matches. Try clearing your filters." else "No matches. Try a shorter search.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                )
            }
        }
        if (filtered) PrimaryAction("Reset filters", onClick = onReset)
        if (searching) {
            if (filtered) SecondaryAction("Clear search", onClick = onClear) else PrimaryAction("Clear search", onClick = onClear)
        }
        TextButton(onClick = onRecommended, contentPadding = PaddingValues(horizontal = 0.dp)) {
            Text("Recommended events", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.width(spacing.space2))
            Icon(Icons.Rounded.NorthEast, null, Modifier.size(16.dp))
        }
    }
}

/** Figma v3 Explore, offline: Gilbert with the crossed Wi-Fi, the gold note, and the next saved booking. */
@Composable
private fun ExploreOffline(nothingCached: Boolean, saved: Event?, onSavedBookings: () -> Unit) {
    val spacing = ScpdTheme.spacing
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.surfaceContainerLowest, shape = MaterialTheme.shapes.large, modifier = Modifier.testTag("explore_offline")) {
        Column(Modifier.fillMaxWidth().padding(spacing.space5), verticalArrangement = Arrangement.spacedBy(spacing.space2)) {
            Image(painterResource(R.drawable.gilbert_offline), null, Modifier.size(64.dp))
            Text("Campus is still here.\nOur connection isn't.", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
            Text(
                if (nothingCached) "Couldn't load events. Saved bookings are safe." else "Showing saved events. Booking needs a connection.",
                style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
            )
        }
    }
    StatusBanner("Saved bookings still work offline.", tone = BannerTone.Warning)
    if (saved != null) {
        Surface(color = colors.surfaceContainerLowest, shape = MaterialTheme.shapes.large) {
            Column(Modifier.fillMaxWidth().padding(spacing.space4), verticalArrangement = Arrangement.spacedBy(spacing.space1)) {
                Text("SAVED ON THIS DEVICE", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                Text(saved.title, style = MaterialTheme.typography.titleLarge)
                Text("Date · ${saved.whenLabel}", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                Text("Venue · ${saved.venue}", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                Spacer(Modifier.height(spacing.space2))
                SecondaryAction("Saved bookings", onClick = onSavedBookings)
            }
        }
    }
}

/** Search field on the campus hero; Home, Explore and My Events share it. */
@Composable
internal fun HeroSearch(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, placeholder: String = "Search events, clubs or skills") {
    val focus = LocalFocusManager.current
    val spacing = ScpdTheme.spacing
    val extra = ScpdTheme.colors
    val shape = MaterialTheme.shapes.medium
    BasicTextField(
        value, onValueChange = onChange,
        modifier = modifier.fillMaxWidth().semantics { contentDescription = placeholder },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = extra.onHero),
        cursorBrush = SolidColor(extra.onHero),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = spacing.minTouchTarget)
                    .background(extra.heroFieldContainer, shape).border(1.dp, extra.heroFieldBorder, shape)
                    .padding(horizontal = spacing.space4, vertical = spacing.space3),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.space2),
            ) {
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            placeholder, style = MaterialTheme.typography.bodyLarge,
                            color = extra.onHeroMuted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    inner()
                }
                Icon(Icons.Rounded.Search, contentDescription = null, Modifier.size(20.dp), tint = extra.onHero)
            }
        },
    )
}

/** Material filter chip: 36dp visual height, 48dp touch target enforced by Material. */
@Composable
private fun HomeFilter(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        modifier = Modifier.heightIn(min = 36.dp),
        leadingIcon = if (selected) {
            { Icon(Icons.Rounded.Check, contentDescription = null, Modifier.size(FilterChipDefaults.IconSize)) }
        } else null,
        shape = PillShape,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = colors.surfaceContainerLowest, labelColor = colors.onSurface,
            selectedContainerColor = colors.primary, selectedLabelColor = colors.onPrimary, selectedLeadingIconColor = colors.onPrimary,
        ),
        border = FilterChipDefaults.filterChipBorder(enabled = true, selected = selected, borderColor = colors.outlineVariant, selectedBorderColor = colors.primary),
    )
}

@Composable
private fun SectionHeading(title: String, onSeeAll: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = ScpdTheme.spacing.minTouchTarget),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ScpdTheme.spacing.space2),
    ) {
        Text(title, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        if (onSeeAll != null) TextButton(onClick = onSeeAll) { Text("See all", style = MaterialTheme.typography.labelMedium) }
    }
}

@Composable
private fun CardTitle(title: String) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(ScpdTheme.spacing.space2)) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Icon(Icons.Rounded.NorthEast, contentDescription = null, Modifier.size(24.dp))
    }
}

@Composable
private fun EventFacts(card: EventCardUi) {
    val type = MaterialTheme.typography
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val event = card.event
    Column(verticalArrangement = Arrangement.spacedBy(ScpdTheme.spacing.space1)) {
        Text(event.clubName, style = type.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text("${event.whenLabel}, ${event.venue}", style = type.bodyMedium, color = muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(
            event.availability(card.booked), style = type.bodyMedium,
            color = if (event.isFull && !card.booked) MaterialTheme.colorScheme.error else muted,
        )
    }
}

@Composable
private fun FeaturedCard(card: EventCardUi, onOpen: () -> Unit) {
    val spacing = ScpdTheme.spacing
    Surface(onClick = onOpen, color = MaterialTheme.colorScheme.surfaceContainerLowest, shape = MaterialTheme.shapes.large) {
        Column {
            EventPoster(card.event, featured = true)
            // The poster already carries the title in large type, so the card shows the facts only.
            Column(Modifier.padding(spacing.space4), verticalArrangement = Arrangement.spacedBy(spacing.space3)) {
                Text(card.event.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                EventFacts(card)
                EventTags(card.event.tags)
            }
        }
    }
}

/** One stop on the Home timeline: the date down the left, a ticket for the event, places as a strip of seats. */
@Composable
private fun ComingUpRow(card: EventCardUi, onOpen: () -> Unit) {
    val spacing = ScpdTheme.spacing
    val colors = MaterialTheme.colorScheme
    val event = card.event
    val start = event.start
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.space3)) {
        Column(
            Modifier.width(40.dp).padding(top = spacing.space2).semantics(mergeDescendants = true) {},
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(start.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.ENGLISH).uppercase(), style = MaterialTheme.typography.labelSmall, color = ScpdTheme.colors.textTertiary)
            Text("${start.dayOfMonth}", style = MaterialTheme.typography.headlineSmall)
            Text(start.month.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.ENGLISH).uppercase(), style = MaterialTheme.typography.labelSmall, color = ScpdTheme.colors.textTertiary)
        }
        Surface(onClick = onOpen, color = colors.surfaceContainerLowest, shape = MaterialTheme.shapes.large, modifier = Modifier.weight(1f).testTag("event_card")) {
            Column {
                Box(Modifier.padding(start = spacing.space3, end = spacing.space3, top = spacing.space3).clip(MaterialTheme.shapes.medium)) { EventPoster(event, featured = false) }
                Column(Modifier.padding(start = spacing.space4, end = spacing.space4, top = spacing.space3, bottom = spacing.space2), verticalArrangement = Arrangement.spacedBy(spacing.space1)) {
                    Text(event.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text("${event.timeLabel}, ${event.venue}", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    Text(card.reason, style = MaterialTheme.typography.labelMedium, color = colors.onTertiaryContainer)
                }
                TicketPerforation(cardPadding = spacing.space4, modifier = Modifier.padding(horizontal = spacing.space4))
                Row(
                    Modifier.padding(start = spacing.space4, end = spacing.space4, top = spacing.space1, bottom = spacing.space3),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.space3),
                ) {
                    PlacesStrip(event.bookedCount, event.capacity, Modifier.weight(1f))
                    val few = !event.isFull && event.placesLeft * 10 <= event.capacity
                    Text(
                        if (event.isFull) "Full, waitlist open" else "${event.placesLeft} of ${event.capacity} left",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (event.isFull || few) colors.error else colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** Ten cells for any capacity: navy = taken, pale teal = free. */
@Composable
private fun PlacesStrip(booked: Int, capacity: Int, modifier: Modifier = Modifier) {
    val taken = if (capacity <= 0) 0 else Math.round(booked * 10f / capacity).coerceIn(0, 10)
    Row(modifier.semantics { contentDescription = "$booked of $capacity places taken" }, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(10) { i ->
            Box(Modifier.weight(1f).height(8.dp).clip(MaterialTheme.shapes.extraSmall).background(if (i < taken) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer))
        }
    }
}

@Composable
private fun EventCard(card: EventCardUi, onOpen: () -> Unit) {
    val spacing = ScpdTheme.spacing
    val colors = MaterialTheme.colorScheme
    Surface(onClick = onOpen, color = colors.surfaceContainerLowest, shape = MaterialTheme.shapes.large, modifier = Modifier.testTag("event_card")) {
        Column(Modifier.padding(spacing.space3), verticalArrangement = Arrangement.spacedBy(spacing.space3)) {
            Box(Modifier.clip(MaterialTheme.shapes.medium)) { EventPoster(card.event, featured = false) }
            Column(Modifier.padding(spacing.space1), verticalArrangement = Arrangement.spacedBy(spacing.space3)) {
                CardTitle(card.event.title)
                EventFacts(card)
                // One short, specific reason from the ranker instead of a generic "For you" badge.
                Text(card.reason, style = MaterialTheme.typography.labelMedium, color = colors.onSecondaryContainer)
            }
        }
    }
}
