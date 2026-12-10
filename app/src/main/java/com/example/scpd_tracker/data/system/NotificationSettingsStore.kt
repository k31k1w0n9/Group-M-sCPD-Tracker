package com.example.scpd_tracker.data.system

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalTime

private val Context.notificationStore by preferencesDataStore(name = "scpd_notifications")

data class NotificationPreferences(
    val eventReminders: Boolean = true,
    val streakReminders: Boolean = false,
    val quietHours: Boolean = true,
    /** Quiet hours in Malaysia time; the period may cross midnight. */
    val quietStart: LocalTime = ReminderSchedule.DEFAULT_QUIET_START,
    val quietEnd: LocalTime = ReminderSchedule.DEFAULT_QUIET_END,
    /** Committee: the s-CPD office approved, asked for changes to, or rejected one of the club's events. */
    val reviewDecisions: Boolean = true,
    /** Committee: an hour before the club's approved event, a nudge to open check-in. */
    val checkInReminders: Boolean = true,
)

class NotificationSettingsStore(private val context: Context) {
    private val eventKey = booleanPreferencesKey("event_reminders")
    private val streakKey = booleanPreferencesKey("streak_reminders")
    private val quietKey = booleanPreferencesKey("quiet_hours")
    private val quietStartKey = intPreferencesKey("quiet_start_minute")
    private val quietEndKey = intPreferencesKey("quiet_end_minute")
    private val reviewKey = booleanPreferencesKey("review_decisions")
    private val checkInKey = booleanPreferencesKey("check_in_reminders")
    private val recipientKey = stringPreferencesKey("reminder_recipient")
    val reminderRecipient: Flow<String?> = context.notificationStore.data.map { it[recipientKey] }

    suspend fun setReminderRecipient(uid: String?) {
        context.notificationStore.edit { preferences ->
            if (uid == null) preferences.remove(recipientKey)
            else preferences[recipientKey] = uid
        }
    }

    val settings: Flow<NotificationPreferences> = context.notificationStore.data.map { data ->
        NotificationPreferences(
            eventReminders = data[eventKey] ?: true,
            streakReminders = data[streakKey] ?: false,
            quietHours = data[quietKey] ?: true,
            quietStart = data[quietStartKey]?.let { LocalTime.of(it / 60, it % 60) } ?: ReminderSchedule.DEFAULT_QUIET_START,
            quietEnd = data[quietEndKey]?.let { LocalTime.of(it / 60, it % 60) } ?: ReminderSchedule.DEFAULT_QUIET_END,
            reviewDecisions = data[reviewKey] ?: true,
            checkInReminders = data[checkInKey] ?: true,
        )
    }

    suspend fun setEventReminders(enabled: Boolean) {
        context.notificationStore.edit { it[eventKey] = enabled }
    }

    suspend fun setStreakReminders(enabled: Boolean) {
        context.notificationStore.edit { it[streakKey] = enabled }
    }

    suspend fun setReviewDecisions(enabled: Boolean) {
        context.notificationStore.edit { it[reviewKey] = enabled }
    }

    suspend fun setCheckInReminders(enabled: Boolean) {
        context.notificationStore.edit { it[checkInKey] = enabled }
    }

    suspend fun setQuietHours(enabled: Boolean) {
        context.notificationStore.edit { it[quietKey] = enabled }
    }

    suspend fun setQuietTimes(start: LocalTime, end: LocalTime) {
        context.notificationStore.edit {
            it[quietStartKey] = start.hour * 60 + start.minute
            it[quietEndKey] = end.hour * 60 + end.minute
        }
    }
}
