package it.matteopinna.myroutines.notifications.data

import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.notifications.domain.AutoRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.time.Instant

private const val OVERDUE_MODE_FIELD = 5

/** How the daily overdue reminder is presented. */
enum class OverdueNotificationMode {
    SUMMARY,
    INDIVIDUAL,
    ;

    companion object {
        fun fromStorage(value: String?): OverdueNotificationMode = entries.firstOrNull { it.name == value } ?: SUMMARY
    }
}

/**
 * Device-local reminder preferences: each device decides whether it rings. [eventDefaultMinutes] is
 * the reminder new events start with, null for none. [overdueMinute] is when the daily summary of late
 * tasks arrives, null when it is off.
 */
data class ReminderPreferences(
    val enabled: Boolean = true,
    val defaultMinute: Int = DEFAULT_MINUTE,
    val snoozeMinutes: Int = DEFAULT_SNOOZE,
    val eventDefaultMinutes: Int? = null,
    val overdueMinute: Int? = null,
    val overdueMode: OverdueNotificationMode = OverdueNotificationMode.SUMMARY,
) {
    companion object {
        const val DEFAULT_MINUTE = 9 * 60
        const val DEFAULT_SNOOZE = 10
        val SNOOZE_CHOICES = listOf(5, 10, 15, 30)
        val EVENT_DEFAULT_CHOICES = listOf(null, 0, 5, 10, 15, 30, 60)
    }
}

class ReminderSettings(
    private val store: KeyValueStore,
) {
    fun observe(): Flow<ReminderPreferences> =
        combine(
            store.observe(KEY_ENABLED),
            store.observe(KEY_DEFAULT_MINUTE),
            store.observe(KEY_SNOOZE),
            store.observe(KEY_EVENT_DEFAULT),
            store.observe(KEY_OVERDUE_MINUTE),
            store.observe(KEY_OVERDUE_MODE),
        ) { values ->
            ReminderPreferences(
                enabled = values[0]?.toBooleanStrictOrNull() ?: true,
                defaultMinute = values[1]?.toIntOrNull() ?: ReminderPreferences.DEFAULT_MINUTE,
                snoozeMinutes = values[2]?.toIntOrNull() ?: ReminderPreferences.DEFAULT_SNOOZE,
                eventDefaultMinutes = values[3]?.toIntOrNull(),
                overdueMinute = values[4]?.toIntOrNull(),
                overdueMode = OverdueNotificationMode.fromStorage(values[OVERDUE_MODE_FIELD]),
            )
        }

    suspend fun autoRules(): Map<String, List<Int>> = observeAuto().first()

    suspend fun current(): ReminderPreferences = observe().first()

    suspend fun setEnabled(enabled: Boolean) = store.put(KEY_ENABLED, enabled.toString())

    suspend fun setDefaultMinute(minute: Int) = store.put(KEY_DEFAULT_MINUTE, minute.toString())

    suspend fun setSnoozeMinutes(minutes: Int) = store.put(KEY_SNOOZE, minutes.toString())

    /** Stored as "none" rather than deleted: the store has no delete, and any non-number means none. */
    suspend fun setEventDefault(minutes: Int?) = store.put(KEY_EVENT_DEFAULT, minutes?.toString() ?: "none")

    suspend fun setOverdueMinute(minute: Int?) = store.put(KEY_OVERDUE_MINUTE, minute?.toString() ?: "none")

    suspend fun setOverdueMode(mode: OverdueNotificationMode) = store.put(KEY_OVERDUE_MODE, mode.name)

    /** Automatic reminders per group (a task category, a calendar), see [AutoRules]. */
    fun observeAuto(): Flow<Map<String, List<Int>>> = store.observe(KEY_AUTO).map { AutoRules.parse(it) }

    suspend fun setAuto(group: String, offsets: List<Int>) {
        val rules = AutoRules.parse(store.observe(KEY_AUTO).first()) + (group to offsets)
        store.put(KEY_AUTO, AutoRules.format(rules))
    }

    /** Until when reminders were already delivered; read only by the engine, never observed. */
    internal suspend fun lastCheck(): Instant? =
        store
            .observe(KEY_LAST_CHECK)
            .first()
            ?.toLongOrNull()
            ?.let(Instant::fromEpochMilliseconds)

    internal suspend fun setLastCheck(at: Instant) = store.put(KEY_LAST_CHECK, at.toEpochMilliseconds().toString())

    private companion object {
        const val KEY_ENABLED = "reminders.enabled"
        const val KEY_DEFAULT_MINUTE = "reminders.default_minute"
        const val KEY_SNOOZE = "reminders.snooze_minutes"
        const val KEY_EVENT_DEFAULT = "reminders.event_default"
        const val KEY_OVERDUE_MINUTE = "reminders.overdue_minute"
        const val KEY_OVERDUE_MODE = "reminders.overdue_mode"
        const val KEY_LAST_CHECK = "reminders.last_check"
        const val KEY_AUTO = "reminders.auto"
    }
}
