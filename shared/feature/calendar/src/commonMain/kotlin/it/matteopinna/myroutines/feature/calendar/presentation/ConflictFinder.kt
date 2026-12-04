package it.matteopinna.myroutines.feature.calendar.presentation

import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.CalendarFeed
import it.matteopinna.myroutines.feature.calendar.domain.ConflictCheck
import it.matteopinna.myroutines.feature.calendar.domain.DayWindow
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.Frequency
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.TimeConflicts
import it.matteopinna.myroutines.feature.calendar.domain.TimeSlot
import it.matteopinna.myroutines.feature.calendar.domain.toItems
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

/**
 * What a timed event overlaps in the calendar (events, Google events, blocks, routines) and the free times
 * it could move to (spec §8 conflicts). Shared by the two editors and by the drag in Calendar and Planner.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class ConflictFinder(
    private val events: EventRepository,
    private val feed: CalendarFeed,
    private val planner: PlannerSource,
    private val zones: ZoneProvider,
) {
    /**
     * Checks the first occurrence of [draft]; items whose ref matches [isSelf] are the event itself (or
     * other occurrences of its series) and never count. All-day drafts never clash.
     */
    fun observe(draft: CalendarEvent, isSelf: (ItemRef) -> Boolean): Flow<ConflictCheck> {
        val zone = zones.current()
        val probe = draft.copy(title = "x", recurrence = draft.recurrence.copy(frequency = Frequency.NONE))
        val mine = probe.toItems(probe.startDate, probe.endDate, zone).firstOrNull()
        if (probe.allDay || mine == null) return flowOf(ConflictCheck.NONE)
        val day = mine.start.date
        val nextDay = day.plus(1, DateTimeUnit.DAY)
        val last = maxOf(mine.end.date, nextDay)
        val own =
            events.observeBetween(day.minus(1, DateTimeUnit.DAY), last.plus(1, DateTimeUnit.DAY)).map {
                it.flatMap { event -> event.toItems(day, last, zone) }
            }
        return combine(own, feed.observe(day, last, zone), window(day), window(nextDay)) { mineList, others, a, b ->
            val items = (mineList + others).filterNot { isSelf(it.ref) }
            TimeConflicts.check(mine.start, mine.end, items) { if (it == day) a else b }
        }
    }

    /** The Planner's hours for [day], so the proposals fall when the user is available. */
    private fun window(day: LocalDate) =
        planner.observeProfile(day).flatMapLatest { profile ->
            planner.observeAvailability(profile).map { DayWindow(it.start, it.end) }
        }
}

/** Matches an internal event, any occurrence of it. */
internal fun eventRef(id: String): (ItemRef) -> Boolean = { it is ItemRef.Event && it.id == id }

/** Matches a cached Google event. */
internal fun googleRef(id: String): (ItemRef) -> Boolean = { it is ItemRef.Google && it.id == id }

/** The event at a proposed free time (given in the user's [zone]), everything else kept. */
internal fun CalendarEvent.movedTo(
    slot: TimeSlot,
    zone: TimeZone,
): CalendarEvent {
    val start = slot.start.toInstant(zone).toLocalDateTime(timeZone)
    val end = slot.end.toInstant(zone).toLocalDateTime(timeZone)
    return copy(startDate = start.date, startTime = start.time, endDate = end.date, endTime = end.time)
}
