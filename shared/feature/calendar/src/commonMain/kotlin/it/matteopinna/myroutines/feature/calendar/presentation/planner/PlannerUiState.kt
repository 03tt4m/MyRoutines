package it.matteopinna.myroutines.feature.calendar.presentation.planner

import it.matteopinna.myroutines.core.routine.RoutineVariant
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.feature.calendar.data.TripNotice
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.planner.Availability
import it.matteopinna.myroutines.feature.calendar.domain.planner.Candidate
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayPlan
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayProfile
import it.matteopinna.myroutines.feature.calendar.domain.planner.DaySituation
import it.matteopinna.myroutines.feature.calendar.domain.planner.MoveSuggestion
import it.matteopinna.myroutines.feature.calendar.domain.planner.ProposedBlock
import it.matteopinna.myroutines.feature.calendar.domain.planner.ProposedMove
import it.matteopinna.myroutines.feature.calendar.domain.planner.Rest
import it.matteopinna.myroutines.feature.calendar.domain.planner.RoutineVariantAdvice
import it.matteopinna.myroutines.feature.calendar.domain.planner.Scored
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

data class PlannerRoutineItem(
    val advice: RoutineVariantAdvice,
    val selectedVariant: RoutineVariant,
    val isOverride: Boolean,
) {
    val effectiveMinutes: Int? get() = advice.routine.minutesFor(selectedVariant)
}

data class PlannerUiState(
    val day: LocalDate,
    val today: LocalDate,
    val now: LocalDateTime,
    val profile: DayProfile,
    val availability: Availability,
    /** Energy and places the user gave for the day (spec §7 inputs). */
    val situation: DaySituation = DaySituation.NONE,
    val plan: DayPlan,
    /** Every candidate with its score, best first, and where the plan puts it. */
    val ranked: List<Pair<Scored, ProposedBlock?>>,
    val excluded: List<Candidate>,
    val timeline: List<CalendarItem>,
    /** The proposal is already in the calendar. */
    val saved: Boolean,
    /** Late tasks that do not fit this day, and the next day with room for each (spec §3 Overdue). */
    val replanning: List<ProposedMove> = emptyList(),
    /** Planned or active routines on this day with variant recommendations (spec §4, §7). */
    val routines: List<PlannerRoutineItem> = emptyList(),
    /** Planned later and marked as doable early, or meant for this day and moved. */
    val early: List<Candidate> = emptyList(),
    val blocked: List<IntRange> = emptyList(),
    val rest: Rest? = null,
    /** True once the user said from when to when to plan this day. */
    val hoursChosen: Boolean = false,
    /** Names the user gave to some of [blocked], such as "Pausa pranzo". */
    val blockedNames: Map<IntRange, String> = emptyMap(),
    /** Tasks that will end after their hard deadline. */
    val late: List<LateTask> = emptyList(),
    /** Better times for tasks the user already placed. */
    val moves: List<MoveSuggestion> = emptyList(),
    /** The user arranged the priorities of this day by hand. */
    val reordered: Boolean = false,
    /** Goes up each time the user asks to work the plan out again. */
    val revision: Int = 0,
    /** What the user fixed that leaves no time to get around. */
    val tripAlerts: List<TripNotice> = emptyList(),
) {
    val canPlan: Boolean get() = day >= today
}
