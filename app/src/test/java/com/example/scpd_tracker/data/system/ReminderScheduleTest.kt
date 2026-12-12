package com.example.scpd_tracker.data.system

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.LocalTime

class ReminderScheduleTest {
    private fun local(value: String) = LocalDateTime.parse(value).atZone(ReminderSchedule.zone)

    @Test
    fun remindersAre24And1HoursBeforeAnEvent() {
        val start = local("2026-11-26T14:00")
        assertEquals(local("2026-11-25T14:00"), ReminderSchedule.reminderAt(start, 24, true))
        assertEquals(local("2026-11-26T13:00"), ReminderSchedule.reminderAt(start, 1, true))
    }

    @Test
    fun quietHoursRescheduleInsteadOfDropping() {
        val start = local("2026-11-26T08:00")
        val oneHour = ReminderSchedule.reminderAt(start, 1, true)
        assertEquals(local("2026-11-25T21:59"), oneHour)
        assertFalse(ReminderSchedule.inQuietHours(oneHour))
        assertTrue(oneHour.isBefore(start))

        val dayAhead = ReminderSchedule.reminderAt(local("2026-11-26T07:30"), 24, true)
        assertEquals(local("2026-11-25T08:00"), dayAhead)
    }

    @Test
    fun lateEveningEvent_remindersMoveToJustBeforeQuietHours() {
        val start = local("2026-11-26T23:00")
        assertEquals(local("2026-11-26T21:59"), ReminderSchedule.reminderAt(start, 1, true))
        assertEquals(local("2026-11-25T21:59"), ReminderSchedule.reminderAt(start, 24, true))
    }

    @Test
    fun earlyMorningEvent_oneHourReminderAtEightWhenStillBeforeStart() {
        assertEquals(local("2026-11-26T08:00"), ReminderSchedule.reminderAt(local("2026-11-26T08:30"), 1, true))
    }

    @Test
    fun quietHoursDisabledKeepsTheRequestedTime() {
        val start = local("2026-11-26T08:30")
        assertEquals(local("2026-11-26T07:30"), ReminderSchedule.reminderAt(start, 1, false))
    }

    @Test
    fun customQuietHours_moveRemindersToTheChosenEdges() {
        val from = LocalTime.of(23, 30)
        val to = LocalTime.of(6, 0)
        // 22:00 is fine with 23:30-06:00, though it was quiet with the default 22:00-08:00.
        assertEquals(local("2026-11-26T22:00"), ReminderSchedule.reminderAt(local("2026-11-26T23:00"), 1, true, from, to))
        // 06:00 is before a 07:00 start and closer than 23:29 the night before.
        assertEquals(local("2026-11-27T06:00"), ReminderSchedule.reminderAt(local("2026-11-27T07:00"), 1, true, from, to))
        assertEquals(local("2026-11-26T23:29"), ReminderSchedule.reminderAt(local("2026-11-27T01:00"), 1, true, from, to))
    }

    @Test
    fun daytimeQuietHours_doNotCrossMidnight() {
        val from = LocalTime.of(13, 0)
        val to = LocalTime.of(15, 0)
        assertTrue(ReminderSchedule.inQuietHours(local("2026-11-26T14:00"), from, to))
        assertFalse(ReminderSchedule.inQuietHours(local("2026-11-26T23:00"), from, to))
        assertEquals(local("2026-11-26T15:00"), ReminderSchedule.reminderAt(local("2026-11-26T16:00"), 2, true, from, to))
        assertEquals(local("2026-11-26T15:00"), ReminderSchedule.quietEndsAfter(local("2026-11-26T14:00"), from, to))
    }

    @Test
    fun equalStartAndEnd_meansNoQuietHours() {
        val t = LocalTime.of(22, 0)
        assertFalse(ReminderSchedule.inQuietHours(local("2026-11-26T22:30"), t, t))
        assertEquals(local("2026-11-26T22:00"), ReminderSchedule.reminderAt(local("2026-11-26T23:00"), 1, true, t, t))
    }

    @Test
    fun reminderOwnerMustMatchTheBookedStudent() {
        assertTrue(ReminderSchedule.canNotifyStudent("u-aisha", "u-aisha"))
        assertFalse(ReminderSchedule.canNotifyStudent("u-aisha", "u-daniel"))
        assertFalse(ReminderSchedule.canNotifyStudent("u-aisha", null))
    }

    @Test
    fun streakRemindersRunOnSundayEvening() {
        val monday = local("2026-11-23T12:00").toInstant()
        assertEquals(local("2026-11-29T18:00"), ReminderSchedule.nextStreakAt(monday))
    }
}
