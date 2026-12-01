package com.example.scpd_tracker.ui.student.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.scpd_tracker.data.AppClock
import com.example.scpd_tracker.data.AttendanceRepository
import com.example.scpd_tracker.data.AuthRepository
import com.example.scpd_tracker.data.BookingRepository
import com.example.scpd_tracker.data.EventRepository
import com.example.scpd_tracker.data.NetworkMonitor
import com.example.scpd_tracker.data.ProgressRepository
import com.example.scpd_tracker.domain.BookingRules
import com.example.scpd_tracker.domain.Policy
import com.example.scpd_tracker.domain.RecommendationRanker
import com.example.scpd_tracker.domain.StreakCalculator
import com.example.scpd_tracker.domain.outcome
import com.example.scpd_tracker.model.AttendanceOutcome
import com.example.scpd_tracker.model.BookingStatus
import com.example.scpd_tracker.model.Event
import com.example.scpd_tracker.model.EventState
import com.example.scpd_tracker.model.ReviewStatus
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** One card in a list: the event, the single most useful reason to show, and whether the student is booked. */
data class EventCardUi(val event: Event, val reason: String, val booked: Boolean)

data class HomeUiState(
    val browsing: Boolean = false,
    val greetingName: String = "",
    val query: String = "",
    val filter: String = FOR_YOU,
    val filters: List<String> = listOf(FOR_YOU, ALL),
    /** A booked event whose check-in is open right now. */
    val happeningNow: Event? = null,
    val points: Int = 0,
    val streakWeeks: Int = 0,
    val featured: EventCardUi? = null,
    val cards: List<EventCardUi> = emptyList(),
    val isLoading: Boolean = true,
    val isOffline: Boolean = false,
) {
    /** Home always lists recommendations; only Explore and search list every event. */
    val recommended: Boolean get() = !browsing && query.isBlank()
    val showFeatured: Boolean get() = recommended && featured != null
    val sectionTitle: String get() = when {
        query.isNotBlank() -> "Search results"
        browsing -> "Events"
        filter == FOR_YOU -> "Coming up for you"
        else -> "$filter for you"
    }

    companion object {
        const val FOR_YOU = "For you"
        const val ALL = "All interests"
    }
}

/**
 * Home and Explore share this ViewModel: Home ranks events for the student (own feature 1),
 * Explore lists every upcoming approved event. Search and filter live in SavedStateHandle.
 */
class HomeViewModel(
    events: EventRepository,
    bookings: BookingRepository,
    attendance: AttendanceRepository,
    progress: ProgressRepository,
    auth: AuthRepository,
    network: NetworkMonitor,
    private val clock: AppClock,
    private val saved: SavedStateHandle,
    private val browsing: Boolean,
) : ViewModel() {

    private val query = saved.getStateFlow(KEY_QUERY, "")
    private val filter = saved.getStateFlow(KEY_FILTER, if (browsing) HomeUiState.ALL else HomeUiState.FOR_YOU)

    private val data = combine(events.studentEvents(), bookings.myBookings(), attendance.myAttendance(), progress.ledger(), auth.currentUser) { e, b, a, l, u ->
        Inputs(e, b, a, l, u?.displayName.orEmpty(), u?.interests.orEmpty())
    }

    val state: StateFlow<HomeUiState> = combine(data, query, filter, network.isOnline) { inputs, q, f, online ->
        build(inputs, q, f, online, browsing)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState(browsing = browsing))

    fun onQuery(value: String) {
        saved[KEY_QUERY] = value
    }

    fun onFilter(value: String) {
        saved[KEY_FILTER] = value
    }

    fun clearSearch() {
        saved[KEY_QUERY] = ""
        saved[KEY_FILTER] = if (browsing) HomeUiState.ALL else HomeUiState.FOR_YOU
    }

    private data class Inputs(
        val events: List<Event>,
        val bookings: List<com.example.scpd_tracker.model.Booking>,
        val attendance: List<com.example.scpd_tracker.model.AttendanceRecord>,
        val ledger: List<com.example.scpd_tracker.model.PointsEntry>,
        val name: String,
        val interests: List<String>,
    )

    private fun build(inputs: Inputs, q: String, savedFilter: String, online: Boolean, browsing: Boolean): HomeUiState {
        // Home is the For you list only. Explore filters by every interest, the student's own first.
        val interestChips = (inputs.interests + Policy.INTEREST_CATEGORIES).distinct()
        val filters = if (browsing) listOf(HomeUiState.ALL) + interestChips else listOf(HomeUiState.FOR_YOU)
        val f = savedFilter.takeIf { it in filters } ?: filters.first()
        val now = clock.now().atZone(Policy.ZONE)
        val bookedIds = inputs.bookings.filter { it.status == BookingStatus.Booked }.map { it.eventId }.toSet()
        val myBooked = inputs.events.filter { it.id in bookedIds && !it.isCancelled }
        val attendedTags = inputs.attendance.filter { it.outcome == AttendanceOutcome.VERIFIED }.flatMap { it.tags }
        val ranked = RecommendationRanker.rank(inputs.events, inputs.interests, attendedTags, myBooked, now)
        val upcoming = inputs.events.filter { it.reviewStatus == ReviewStatus.Approved && !it.isCancelled && it.end.isAfter(now) }

        fun reasonFor(event: Event): String = when {
            event.id in bookedIds -> "You're booked"
            else -> ranked.firstOrNull { it.event.id == event.id }?.reasons?.first()
                ?: myBooked.firstOrNull { BookingRules.overlaps(it, event) }?.let { "Clashes with ${it.title}" }
                ?: "Something new to try"
        }

        val tagFilter = f.takeIf { it != HomeUiState.FOR_YOU && it != HomeUiState.ALL }
        val searching = q.isNotBlank()
        val featuredEvent = upcoming.firstOrNull { it.featured && it.start.isAfter(now) && (tagFilter == null || tagFilter in it.tags) }
            .takeIf { !browsing && !searching }
        val cards = if (!browsing && !searching) {
            // Home: the same ranked recommendations for every chip, narrowed to the chosen interest.
            ranked.filter { it.event.id != featuredEvent?.id && (tagFilter == null || tagFilter in it.event.tags) }
                .map { EventCardUi(it.event, it.reasons.first(), false) }
        } else {
            upcoming.asSequence()
                .filter { tagFilter == null || tagFilter in it.tags }
                .filter { e -> !searching || listOf(e.title, e.clubName, e.venue, e.tags.joinToString(" ")).any { it.contains(q.trim(), ignoreCase = true) } }
                .map { EventCardUi(it, reasonFor(it), it.id in bookedIds) }
                .toList()
        }

        val weeksWithEvents = inputs.events.filter { it.reviewStatus == ReviewStatus.Approved && !it.isCancelled }
            .map { StreakCalculator.weekStart(it.start.toLocalDate()) }.toSet()
        val verifiedDates = inputs.attendance.filter { it.outcome == AttendanceOutcome.VERIFIED }.map { it.eventDate }

        return HomeUiState(
            browsing = browsing,
            greetingName = inputs.name.substringBefore(' '),
            query = q,
            filter = f,
            filters = filters,
            happeningNow = myBooked.firstOrNull { it.state == EventState.CheckInOpen },
            points = inputs.ledger.sumOf { it.points },
            streakWeeks = StreakCalculator.currentStreak(verifiedDates, weeksWithEvents, now.toLocalDate()),
            featured = featuredEvent?.let { EventCardUi(it, reasonFor(it), it.id in bookedIds) },
            cards = cards,
            isLoading = false,
            isOffline = !online,
        )
    }

    private companion object {
        const val KEY_QUERY = "query"
        const val KEY_FILTER = "filter"
    }
}
