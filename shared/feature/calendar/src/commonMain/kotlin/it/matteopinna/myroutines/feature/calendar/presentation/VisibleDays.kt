package it.matteopinna.myroutines.feature.calendar.presentation

import it.matteopinna.myroutines.core.time.DAYS_PER_WEEK
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.CalendarLayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

private const val THREE_DAYS = 3

internal const val AGENDA_DAYS = 30

private const val MONTH_GRID_DAYS = 42

enum class CalendarView {
    DAY,
    THREE_DAYS,
    WEEK,
    MONTH,
    AGENDA,
}

data class CalendarUiState(
    val view: CalendarView,
    val anchor: LocalDate,
    val today: LocalDate,
    val now: LocalDateTime,
    val days: List<LocalDate>,
    val items: List<CalendarItem>,
    val hidden: Set<CalendarLayer>,
) {
    val from: LocalDate get() = days.first()
    val to: LocalDate get() = days.last()
}

/** Visible days for a view around [anchor]. Weeks start on Monday. */
internal fun visibleDays(view: CalendarView, anchor: LocalDate): List<LocalDate> {
    val (first, count) =
        when (view) {
            CalendarView.DAY -> {
                anchor to 1
            }

            CalendarView.THREE_DAYS -> {
                anchor to THREE_DAYS
            }

            CalendarView.WEEK -> {
                anchor.minus(anchor.dayOfWeek.ordinal, DateTimeUnit.DAY) to DAYS_PER_WEEK
            }

            CalendarView.MONTH -> {
                val firstOfMonth = LocalDate(anchor.year, anchor.month, 1)
                firstOfMonth.minus(firstOfMonth.dayOfWeek.ordinal, DateTimeUnit.DAY) to MONTH_GRID_DAYS
            }

            CalendarView.AGENDA -> {
                anchor to AGENDA_DAYS
            }
        }
    return List(count) { first.plus(it, DateTimeUnit.DAY) }
}

private const val TICK_MS = 30_000L

/** Ticks so the "now" line and today's highlight move on their own. */
internal fun minuteTicks(clock: Clock, zones: ZoneProvider): Flow<LocalDateTime> =
    flow {
        while (true) {
            emit(clock.now().toLocalDateTime(zones.current()))
            delay(TICK_MS)
        }
    }.distinctUntilChanged { old, new -> old.hour == new.hour && old.minute == new.minute }
