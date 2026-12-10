package it.matteopinna.myroutines.feature.calendar.presentation.planner

import it.matteopinna.myroutines.core.goals.GoalSignals
import it.matteopinna.myroutines.core.routine.RoutineSignals
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.minuteOfDay
import it.matteopinna.myroutines.core.work.LateTaskSource
import it.matteopinna.myroutines.feature.calendar.domain.CalendarFeed
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.domain.HardDeadline
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.ScheduledTask
import it.matteopinna.myroutines.feature.calendar.domain.planner.Candidate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDateTime
import kotlin.time.Clock

private const val USUAL_MINUTES = 15

/** What today's plan finds late, plus what has not enough time left whatever the plan. */
internal class DeadlineWatch(
    events: EventRepository,
    feed: CalendarFeed,
    google: GoogleEventRepository,
    private val source: PlannerSource,
    clock: Clock,
    private val zones: ZoneProvider,
    goals: GoalSignals,
    routines: RoutineSignals,
) : LateTaskSource {
    private val inputs = PlannerInputs(events, feed, google, source, clock, zones, goals, routines)

    override fun observe(): Flow<Set<String>> {
        val today = inputs.now.map { it.date }.distinctUntilChanged()
        return combine(
            inputs.dayData(today),
            inputs.candidates,
            source.observeWeights(),
            inputs.now,
        ) { data, candidates, weights, now ->
            val plan =
                buildPlannerState(now.date, data, candidates, weights, emptySet(), now, zones.current())
            plan.late.mapTo(mutableSetOf()) { it.id } + outOfTime(candidates, data.scheduled, now)
        }.distinctUntilChanged()
    }
}

/** Tasks whose length no longer fits between now and the deadline, or whose own time is past it. */
internal fun outOfTime(
    candidates: List<Candidate>,
    scheduled: List<ScheduledTask>,
    now: LocalDateTime,
): Set<String> {
    fun HardDeadline.tooClose(length: Int) = isPassedBy(now.date, now.time.minuteOfDay() + length)
    val open =
        candidates.filter { it.deadline?.tooClose(it.plannedLength ?: USUAL_MINUTES) == true }.map { it.id }
    val fixed =
        scheduled.filter { it.endsAfterDeadline || it.deadline?.tooClose(it.length) == true }.map { it.id }
    return (open + fixed).toSet()
}
