package it.matteopinna.myroutines.feature.calendar.presentation.review

import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.planner.Availability
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayProfile
import it.matteopinna.myroutines.feature.calendar.domain.planner.Scored
import it.matteopinna.myroutines.feature.calendar.domain.review.DayLoad
import it.matteopinna.myroutines.feature.calendar.domain.review.PlanReview
import it.matteopinna.myroutines.feature.calendar.domain.review.weekStart
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** One day of the week being planned. [tasks] are the open tasks planned on it, proposal included. */
data class WeekDay(
    val load: DayLoad,
    val profile: DayProfile,
    val commitmentMinutes: Int,
    val tasks: List<WeekTask>,
) {
    val day: LocalDate get() = load.day
}

data class WeekTask(
    val scored: Scored,
    val minutes: Int,
    /** Only in the proposal, not saved yet. */
    val proposed: Boolean,
)

data class WeekPlanUiState(
    val weekStart: LocalDate,
    val today: LocalDate,
    val days: List<WeekDay>,
    /** Open tasks with no day this week (or a day already gone), best first, proposal excluded. */
    val unplanned: List<Scored>,
    /** Tasks the proposal could not fit. */
    val left: List<Scored>,
    val hasProposal: Boolean,
    val saved: PlanReview?,
    val byId: Map<String, Scored>,
    val defaultMinutes: Int,
) {
    val weekEnd: LocalDate get() = weekStart.plus(DAYS_IN_WEEK - 1, DateTimeUnit.DAY)
    val canPlan: Boolean get() = weekEnd >= today
}

internal data class WeekData(
    val start: LocalDate,
    val saved: PlanReview?,
    val events: List<CalendarEvent>,
    val items: List<CalendarItem>,
    val profiles: List<DayProfile>,
    val availability: List<Availability>,
    /** Rest and kept-free times of each day. */
    val kept: List<List<IntRange>> = emptyList(),
)
