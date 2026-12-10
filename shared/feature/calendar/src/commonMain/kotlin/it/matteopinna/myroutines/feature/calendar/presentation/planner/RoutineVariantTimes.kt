package it.matteopinna.myroutines.feature.calendar.presentation.planner

import it.matteopinna.myroutines.core.routine.RoutinePlanCandidate
import it.matteopinna.myroutines.core.routine.RoutineVariant
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.minutes

/** The routines of the day, each as long as the variant chosen for it. */
internal fun adjustRoutineItems(
    others: List<CalendarItem>,
    plannedRoutines: List<RoutinePlanCandidate>,
    overrides: Map<String, RoutineVariant>,
    zone: TimeZone,
): List<CalendarItem> {
    if (overrides.isEmpty() || plannedRoutines.isEmpty()) return others
    val byId = plannedRoutines.associateBy { it.routineId }
    return others.map { item ->
        val ref = item.ref
        if (ref !is ItemRef.Routine || item.allDay) return@map item
        val routine = byId[ref.id] ?: return@map item
        val chosen = overrides[ref.id]?.takeIf { it in routine.availableVariants } ?: return@map item
        if (chosen == routine.defaultVariant) return@map item
        val minutes = routine.minutesFor(chosen)?.takeIf { it > 0 } ?: return@map item
        item.copy(
            end =
                item.start
                    .toInstant(zone)
                    .plus(minutes.minutes)
                    .toLocalDateTime(zone),
        )
    }
}
