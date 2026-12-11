package it.matteopinna.myroutines.feature.calendar.presentation.planner

import it.matteopinna.myroutines.core.routine.RoutinePlanCandidate
import it.matteopinna.myroutines.core.routine.RoutineVariant
import it.matteopinna.myroutines.feature.calendar.data.PlannerTrips
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ScheduledTask
import it.matteopinna.myroutines.feature.calendar.domain.planner.Availability
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayProfile
import it.matteopinna.myroutines.feature.calendar.domain.planner.DaySituation
import it.matteopinna.myroutines.feature.calendar.domain.planner.Replanner
import it.matteopinna.myroutines.feature.calendar.domain.planner.Rest
import kotlinx.datetime.LocalDate

/** Everything read about the day the Planner shows. */
internal data class PlannerDayData(
    val events: List<CalendarEvent>,
    val others: List<CalendarItem>,
    val profile: DayProfile,
    val availability: Availability,
    val situation: DaySituation,
    /** Busy minutes of each of the next [Replanner.DAYS_AHEAD] days, for the replanning proposal. */
    val upcomingBusy: Map<LocalDate, List<IntRange>>,
    val routines: List<RoutinePlanCandidate>,
    val routineVariants: Map<String, RoutineVariant>,
    val blocked: List<IntRange> = emptyList(),
    val rest: Rest? = null,
    /** True once the user said from when to when to plan this day. */
    val hoursChosen: Boolean = false,
    val blockedNames: Map<IntRange, String> = emptyMap(),
    /** Tasks the stored proposal of another day, today or later, already holds. */
    val placedElsewhere: Set<String> = emptySet(),
    /** Open tasks with a day, for the times the user fixed past a hard deadline. */
    val scheduled: List<ScheduledTask> = emptyList(),
    val trips: PlannerTrips = PlannerTrips(),
    /** The priorities as the user arranged them. */
    val order: List<String> = emptyList(),
)
