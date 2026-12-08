package it.matteopinna.myroutines.feature.calendar.presentation.planner

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.goals.GoalPush
import it.matteopinna.myroutines.core.goals.GoalSignals
import it.matteopinna.myroutines.core.routine.RoutinePlanCandidate
import it.matteopinna.myroutines.core.routine.RoutineSignals
import it.matteopinna.myroutines.core.routine.RoutineVariant
import it.matteopinna.myroutines.core.rule.RuleContext
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals

class PlannerChosenDayTest : PlannerViewModelFixture() {
    @Test
    fun aTaskWithOnlyItsDayIsProposedThatDayAndNoOther() =
        runTest {
            insertTask("today", day)
            insertTask("tomorrow", day.plus(DatePeriod(days = 1)))
            val goals =
                object : GoalSignals {
                    override fun observeTaskPushes() = flowOf(emptyMap<String, GoalPush>())

                    override fun observeGoalsNeedingTime() = flowOf(emptyList<GoalPush>())
                }
            val viewModel = PlannerViewModel(events, feed, google, source, clock, SystemZoneProvider, goals, NoRoutines)
            val collector = backgroundScope.launch { viewModel.state.collect {} }

            val state = viewModel.state.filterNotNull().first()

            assertEquals(listOf("today"), state.ranked.map { it.first.candidate.id })
            collector.cancel()
        }

    private fun insertTask(id: String, planned: LocalDate) {
        val now = clock.now().toEpochMilliseconds()
        database.taskQueries.insert(
            id,
            null,
            id,
            "",
            "TODO",
            0,
            0,
            null,
            0,
            planned.toString(),
            30,
            0,
            null,
            now,
            now,
            null,
            null,
            "TARGET",
            null,
            null,
        )
    }
}

private object NoRoutines : RoutineSignals {
    override fun observePlannedOn(day: LocalDate, context: RuleContext) = flowOf(emptyList<RoutinePlanCandidate>())

    override suspend fun start(routineId: String, variant: RoutineVariant) = Outcome.Success("")
}
