package it.matteopinna.myroutines.feature.calendar.presentation.review

import it.matteopinna.myroutines.core.time.MINUTES_PER_DAY
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.EventOrigin
import it.matteopinna.myroutines.feature.calendar.domain.planner.Candidate
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayPlanner
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayProfile
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlannerScoring
import it.matteopinna.myroutines.feature.calendar.domain.planner.ScoreWeights
import it.matteopinna.myroutines.feature.calendar.domain.planner.Scored
import it.matteopinna.myroutines.feature.calendar.domain.review.DayLoad
import it.matteopinna.myroutines.feature.calendar.domain.review.weekStart
import it.matteopinna.myroutines.feature.calendar.domain.toItems
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

private const val ROUND_MINUTES = 5

/** Turns the week's data into what the page shows: each day's load and the tasks still without a day. */
internal class WeekPlanBuilder(
    private val clock: Clock,
    private val zones: ZoneProvider,
) {
    fun build(
        data: WeekData,
        candidates: List<Candidate>,
        weights: ScoreWeights,
        proposed: Map<String, LocalDate>,
    ): WeekPlanUiState {
        val start = data.start
        val now = clock.now().toLocalDateTime(zones.current())
        val today = now.date
        val end = start.plus(DAYS_IN_WEEK - 1, DateTimeUnit.DAY)
        val scoreDay = maxOf(today, start)
        // The Planner's blocks are the tasks themselves: counting them as commitments would count them twice.
        val commitments =
            data.events.filter { it.origin != EventOrigin.PLANNER }.flatMap {
                it.toItems(
                    start,
                    end,
                    zones.current(),
                )
            } +
                data.items
        val scored = candidates.associate { it.id to PlannerScoring.score(it, scoreDay, weights = weights) }
        val days = (0 until DAYS_IN_WEEK).map { weekDay(data, it, now, commitments, candidates, scored, proposed) }
        val unplanned =
            candidates
                .filter {
                    it.id !in proposed &&
                        // A task that starts after this week has nowhere to go in it.
                        it.hasStartedBy(end) &&
                        it.plannedDate.let { planned ->
                            planned == null || planned < scoreDay
                        }
                }.map { scored.getValue(it.id) }
                .sortedByDescending { it.score }
        val firstOpen = days.firstOrNull { it.day >= today } ?: days.first()
        return WeekPlanUiState(
            weekStart = start,
            today = today,
            days = days,
            byId = scored,
            defaultMinutes =
                (data.availability.getOrNull(days.indexOf(firstOpen)) ?: firstOpen.profile.defaults).defaultTaskMinutes,
            unplanned = unplanned,
            left = if (proposed.isEmpty()) emptyList() else unplanned,
            hasProposal = proposed.isNotEmpty(),
            saved = data.saved,
        )
    }

    private fun weekDay(
        data: WeekData,
        offset: Int,
        now: LocalDateTime,
        commitments: List<CalendarItem>,
        candidates: List<Candidate>,
        scored: Map<String, Scored>,
        proposed: Map<String, LocalDate>,
    ): WeekDay {
        val start = data.start
        val today = now.date
        val day = start.plus(offset, DateTimeUnit.DAY)
        val profile = data.profiles.getOrElse(offset) { DayProfile.NORMAL }
        val availability = data.availability.getOrNull(offset) ?: profile.defaults
        val busy =
            commitments
                .filter { it.takesPlanTime && it.touches(day) }
                .map { it.minutesOn(day) }
        val fromMinute =
            when {
                day < today -> MINUTES_PER_DAY
                day > today -> 0
                else -> (now.hour * 60 + now.minute + ROUND_MINUTES - 1) / ROUND_MINUTES * ROUND_MINUTES
            }
        val kept = data.kept.getOrNull(offset) ?: DayKept(null, emptyList(), emptyMap())
        val taken = busy + kept.blocked + kept.rest?.ranges().orEmpty()
        val capacity = DayPlanner.plan(availability, fromMinute, taken, emptyList()).capacityMinutes
        val tasks =
            candidates
                .filter { (proposed[it.id] ?: it.plannedDate) == day }
                .map {
                    WeekTask(
                        scored.getValue(it.id),
                        it.plannedLength ?: availability.defaultTaskMinutes,
                        it.id in proposed,
                    )
                }.sortedByDescending { it.scored.score }
        return WeekDay(
            load = DayLoad(day, capacity, tasks.sumOf { it.minutes }),
            profile = profile,
            commitmentMinutes = busy.sumOf { it.last - it.first },
            tasks = tasks,
            kept = kept,
            alerts =
                data.trips
                    .alertsOf(
                        day,
                        commitments,
                        data.starts.getOrNull(offset),
                        data.trips.placesOf(data.scheduled),
                        fromMinute,
                    ).map { it.alert },
        )
    }
}
