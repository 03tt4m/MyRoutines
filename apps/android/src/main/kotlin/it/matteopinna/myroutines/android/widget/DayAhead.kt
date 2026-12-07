package it.matteopinna.myroutines.android.widget

import it.matteopinna.myroutines.core.routine.RoutinePlanCandidate
import it.matteopinna.myroutines.core.routine.RoutineSignals
import it.matteopinna.myroutines.core.rule.RuleContext
import it.matteopinna.myroutines.core.rule.RuleContextProvider
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.feature.calendar.domain.CalendarFeed
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.upcomingItems
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/** The most rows a list widget shows. */
internal const val MAX_ROWS = 8

/** What the routine and calendar widgets list. */
data class Ahead(
    val today: LocalDate,
    val routines: List<RoutinePlanCandidate>,
    val events: List<CalendarItem>,
)

/** Today's routines and the next items of the calendar, followed across midnight. */
class DayAhead(
    private val routines: RoutineSignals,
    private val calendar: CalendarFeed,
    private val rules: RuleContextProvider,
    private val clock: Clock,
    private val zones: ZoneProvider,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(): Flow<Ahead> =
        minutes()
            .map { Day(it.date, rules.places(), rules.calendarDays()) }
            .distinctUntilChanged()
            .flatMapLatest(::observeFrom)

    /** What the routine triggers look at: when it changes, the day is read again. */
    private data class Day(
        val date: LocalDate,
        val places: Set<String>,
        val calendarDays: Set<LocalDate>,
    )

    private fun observeFrom(day: Day): Flow<Ahead> {
        val today = day.date
        val zone = zones.current()
        val context = RuleContext(now = now().time, today = today, places = day.places, calendarDays = day.calendarDays)
        return combine(
            routines.observePlannedOn(today, context),
            calendar.observe(today, today.plus(DatePeriod(days = DAYS_AHEAD)), zone),
            minutes(),
        ) { planned, items, now ->
            Ahead(
                today = today,
                // Done ones last: a widget set to show them lists what is still to do first.
                routines = planned.sortedWith(compareBy({ it.doneOnDay }, { it.preferredMinute ?: Int.MAX_VALUE })),
                events = upcomingItems(items, now, MAX_ROWS),
            )
        }.distinctUntilChanged()
    }

    /** The local time now, and again every minute. */
    private fun minutes(): Flow<LocalDateTime> =
        flow {
            while (true) {
                emit(now())
                delay(MINUTE_MS)
            }
        }

    private fun now(): LocalDateTime = clock.now().toLocalDateTime(zones.current())

    private companion object {
        const val DAYS_AHEAD = 7
        const val MINUTE_MS = 60_000L
    }
}
