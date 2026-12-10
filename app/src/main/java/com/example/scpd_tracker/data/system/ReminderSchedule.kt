package com.example.scpd_tracker.data.system

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

// keep reminder times out of the configured quiet period.
internal object ReminderSchedule {
    val zone: ZoneId = ZoneId.of("Asia/Kuala_Lumpur")

    fun canNotifyStudent(targetUid: String?, storedUid: String?): Boolean =
        targetUid != null && targetUid == storedUid

    val DEFAULT_QUIET_START: LocalTime = LocalTime.of(22, 0)
    val DEFAULT_QUIET_END: LocalTime = LocalTime.of(8, 0)

    /** Quiet hours run from [from] (inclusive) to [to] (exclusive) and may cross midnight. Equal times mean no quiet period. */
    fun inQuietHours(at: ZonedDateTime, from: LocalTime = DEFAULT_QUIET_START, to: LocalTime = DEFAULT_QUIET_END): Boolean {
        val t = at.withZoneSameInstant(zone).toLocalTime()
        return when {
            from == to -> false
            from < to -> t >= from && t < to
            else -> t >= from || t < to
        }
    }

    /** The end of the quiet period [at] falls in (call only when [inQuietHours] is true). */
    fun quietEndsAfter(at: ZonedDateTime, from: LocalTime = DEFAULT_QUIET_START, to: LocalTime = DEFAULT_QUIET_END): ZonedDateTime {
        val local = at.withZoneSameInstant(zone)
        val end = local.toLocalDate().atTime(to).atZone(zone)
        return if (end.isAfter(local)) end else end.plusDays(1)
    }

    fun reminderAt(
        start: ZonedDateTime, hoursBefore: Long, quietHours: Boolean,
        from: LocalTime = DEFAULT_QUIET_START, to: LocalTime = DEFAULT_QUIET_END,
    ): ZonedDateTime {
        val intended = start.minusHours(hoursBefore)
        if (!quietHours || !inQuietHours(intended, from, to)) return intended

        // The edges of the quiet period around the intended time: a minute before it starts, and when it ends.
        val local = intended.withZoneSameInstant(zone)
        val startedYesterday = from > to && local.toLocalTime() < to
        val began = local.toLocalDate().let { if (startedYesterday) it.minusDays(1) else it }.atTime(from).atZone(zone)
        val evening = began.minusMinutes(1)
        val morning = quietEndsAfter(intended, from, to)
        // Use whichever edge is closer to the intended time. The later edge only works if it is still before the event.
        val morningGap = Duration.between(intended, morning)
        val eveningGap = Duration.between(evening, intended)
        return if (morning.isBefore(start) && morningGap < eveningGap) morning else evening
    }

    fun nextStreakAt(now: Instant): ZonedDateTime {
        val local = now.atZone(zone)
        var next = local.toLocalDate().atTime(18, 0).atZone(zone)
        while (next.dayOfWeek != DayOfWeek.SUNDAY || !next.isAfter(local)) {
            next = next.plusDays(1)
        }
        return next
    }
}
