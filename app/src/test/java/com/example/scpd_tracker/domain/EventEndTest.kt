package com.example.scpd_tracker.domain

import com.example.scpd_tracker.model.EventState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EventEndTest {
    private val afterEnd = myt("2026-12-20T10:00")

    @Test fun pastItsEndTime_eventHasEnded() = assertTrue(testEvent(state = EventState.CheckInClosed).hasEnded(afterEnd))

    @Test fun checkInStillOpen_eventStaysLivePastItsEndTime() =
        assertFalse(testEvent(state = EventState.CheckInOpen).hasEnded(afterEnd))

    @Test fun beforeItsEndTime_eventHasNotEnded() = assertFalse(testEvent().hasEnded(myt("2026-11-25T15:00")))
}
