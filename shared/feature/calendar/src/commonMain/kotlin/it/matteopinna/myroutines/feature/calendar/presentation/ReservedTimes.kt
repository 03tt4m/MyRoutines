package it.matteopinna.myroutines.feature.calendar.presentation

import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.planner.BlockedScope
import it.matteopinna.myroutines.feature.calendar.domain.planner.ReservedTime
import it.matteopinna.myroutines.feature.calendar.domain.toItems
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

private const val MAX_RESERVED_DAYS = 7

/** The times the Planner keeps free, shown in the calendar and changed from it. */
internal class ReservedTimes(
    private val planner: PlannerSource,
    private val scope: CoroutineScope,
) {
    /** Day and week views show them; a month would be all of them. */
    fun items(days: List<LocalDate>): Flow<List<CalendarItem>> =
        if (days.size > MAX_RESERVED_DAYS) {
            flowOf(emptyList())
        } else {
            combine(days.map { day -> planner.observeReserved(day).map { it.toItems(day) } }) { it.toList().flatten() }
        }

    /** Renames or places one kept-free time of one day, or frees it. */
    fun save(ref: ItemRef.Reserved, name: String, location: String, remove: Boolean) {
        scope.launch {
            val range = ref.startMinute..ref.endMinute
            val others = planner.observeReserved(ref.day).first().filter { it.range != range }
            val kept = if (remove) others else others + ReservedTime(range, name.trim(), location.trim())
            planner.setBlockedHours(
                ref.day,
                kept.map { it.range },
                BlockedScope.THIS_DAY,
                kept.filter { it.name.isNotEmpty() }.associate { it.range to it.name },
                kept.filter { it.location.isNotEmpty() }.associate { it.range to it.location },
            )
        }
    }
}
