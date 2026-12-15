package it.matteopinna.myroutines.feature.calendar.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.Presence
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.auto_group_app
import it.matteopinna.myroutines.notifications.domain.AnchorOccurrence
import it.matteopinna.myroutines.notifications.domain.AutoCandidate
import it.matteopinna.myroutines.notifications.domain.AutoGroup
import it.matteopinna.myroutines.notifications.domain.AutoKind
import it.matteopinna.myroutines.notifications.domain.AutoReminderSource
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.getString
import kotlin.time.Instant

private const val APP_GROUP = "event:app"

/** The calendars the automatic reminders can be set for (the app's own and the Google ones) and their events. */
internal class EventAutoReminders(
    private val database: MyRoutinesDatabase,
    private val events: EventRepository,
    private val zones: ZoneProvider,
    private val dispatchers: AppDispatchers,
) : AutoReminderSource {
    override fun observeChanges(): Flow<Unit> =
        database.googleCalendarQueries
            .selectCalendars()
            .asFlow()
            .map { }

    override fun observeGroups(): Flow<List<AutoGroup>> =
        database.googleCalendarQueries
            .selectCalendars()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { calendars ->
                listOf(AutoGroup(APP_GROUP, getString(Res.string.auto_group_app), AutoKind.EVENTS)) +
                    calendars.filter { it.selected != 0L }.map {
                        AutoGroup(
                            "event:g:${it.id}",
                            it.title,
                            AutoKind.EVENTS,
                        )
                    }
            }

    override suspend fun candidates(from: LocalDate, to: LocalDate): List<AutoCandidate> =
        own(from, to) + google(from, to)

    private suspend fun own(from: LocalDate, to: LocalDate): List<AutoCandidate> =
        events
            .observeBetween(from, to)
            .first()
            .filter { it.kind == EventKind.EVENT && it.presence != Presence.ABSENT }
            .flatMap { event ->
                event
                    .occurrenceStarts(from, to)
                    .filter { it >= from }
                    .map { day ->
                        val occurrence =
                            AnchorOccurrence(
                                event.id,
                                ReminderAnchor.START,
                                day,
                                event.startTime,
                                event.timeZone,
                                event.title,
                                endsAt = event.endOfOccurrence(day),
                            )
                        AutoCandidate(APP_GROUP, ReminderTargetType.EVENT, occurrence)
                    }
            }

    private suspend fun google(from: LocalDate, to: LocalDate): List<AutoCandidate> =
        withContext(dispatchers.io) {
            val zone = zones.current()
            val low = from.atStartOfDayIn(zone).toEpochMilliseconds()
            val high = to.atStartOfDayIn(zone).toEpochMilliseconds() + MILLIS_PER_DAY
            database.googleCalendarQueries
                .selectEventsBetween(low, high)
                .executeAsList()
                .map { row ->
                    val allDay = row.start_date != null
                    val eventZone = row.time_zone?.let { runCatching { TimeZone.of(it) }.getOrNull() } ?: zone
                    val start = Instant.fromEpochMilliseconds(row.start_at).toLocalDateTime(eventZone)
                    val occurrence =
                        AnchorOccurrence(
                            row.id,
                            ReminderAnchor.START,
                            row.start_date?.let(LocalDate::parse) ?: start.date,
                            if (allDay) null else start.time,
                            eventZone,
                            row.title,
                            endsAt = Instant.fromEpochMilliseconds(row.end_at),
                        )
                    AutoCandidate("event:g:${row.calendar_id}", ReminderTargetType.EVENT, occurrence)
                }.filter { it.occurrence.date in from..to }
        }

    private companion object {
        const val MILLIS_PER_DAY = 86_400_000L
    }
}
