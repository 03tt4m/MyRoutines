package it.matteopinna.myroutines.notifications.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.MINUTES_PER_HOUR
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.notifications.data.NotificationCenter
import it.matteopinna.myroutines.notifications.data.ReminderPreferences
import it.matteopinna.myroutines.notifications.data.ReminderSettings
import it.matteopinna.myroutines.notifications.domain.NotificationEntry
import it.matteopinna.myroutines.notifications.engine.NotificationActions
import it.matteopinna.myroutines.notifications.engine.ReminderEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

enum class CenterFilter { ALL, UNREAD, SNOOZED, UPCOMING }

data class UpcomingReminder(
    val title: String,
    val at: Instant,
    val important: Boolean,
)

data class CenterState(
    val entries: List<NotificationEntry> = emptyList(),
    val upcoming: List<UpcomingReminder> = emptyList(),
    val filter: CenterFilter = CenterFilter.ALL,
    val preferences: ReminderPreferences = ReminderPreferences(),
    val loaded: Boolean = false,
) {
    val visible: List<NotificationEntry>
        get() =
            when (filter) {
                CenterFilter.ALL -> entries
                CenterFilter.UNREAD -> entries.filter { it.isUnread }
                CenterFilter.SNOOZED -> entries.filter { it.isSnoozed }
                CenterFilter.UPCOMING -> emptyList()
            }
}

class NotificationCenterViewModel(
    private val center: NotificationCenter,
    private val engine: ReminderEngine,
    private val actions: NotificationActions,
    settings: ReminderSettings,
    private val clock: Clock,
    private val zones: ZoneProvider,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages
    private val filter = MutableStateFlow(CenterFilter.ALL)

    /** Recomputed when reminders change and every minute, so passed ones leave the list. */
    private val upcoming =
        merge(engine.observeInputs(), everyMinute()).map {
            engine.upcoming(UPCOMING_WINDOW).take(UPCOMING_LIMIT).map {
                UpcomingReminder(it.occurrence.title, it.dueAt, it.reminder.spec.important)
            }
        }

    val state: StateFlow<CenterState> =
        combine(center.observeRecent(), upcoming, filter, settings.observe()) { entries, next, current, preferences ->
            CenterState(entries, next, current, preferences, loaded = true)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CenterState())

    val zone: TimeZone get() = zones.current()

    fun today(): LocalDate = clock.now().toLocalDateTime(zone).date

    fun setFilter(value: CenterFilter) {
        filter.value = value
    }

    fun complete(entry: NotificationEntry) = launch { actions.complete(entry.id) }

    fun open(entry: NotificationEntry) = viewModelScope.launch { actions.open(entry.id) }

    fun markRead(entry: NotificationEntry) = launch { actions.markRead(entry.id) }

    fun delete(entry: NotificationEntry) = launch { actions.delete(entry.id) }

    fun snooze(entry: NotificationEntry, minutes: Int) = launch { actions.snooze(entry.id, minutes) }

    /** Tomorrow at the time of reminders without a time. */
    fun snoozeTomorrow(entry: NotificationEntry) =
        launch {
            val tomorrow = today().plus(1, DateTimeUnit.DAY)
            val minute = state.value.preferences.defaultMinute
            actions.snoozeUntil(
                entry.id,
                LocalDateTime(
                    tomorrow.year,
                    tomorrow.month,
                    tomorrow.day,
                    minute / MINUTES_PER_HOUR,
                    minute % MINUTES_PER_HOUR,
                ).toInstant(zone),
            )
        }

    fun markAllRead() = launch { center.markAllRead() }

    fun deleteRead() = launch { center.deleteRead() }

    private fun launch(block: suspend () -> Outcome<Unit>) {
        viewModelScope.launch { queue.reportFailure(block()) }
    }

    private fun everyMinute() =
        flow {
            while (true) {
                emit(Unit)
                delay(1.minutes)
            }
        }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val UPCOMING_LIMIT = 5
        val UPCOMING_WINDOW = 24.hours
    }
}
