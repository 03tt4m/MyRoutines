package it.matteopinna.myroutines.feature.calendar.presentation.planner

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.goals.GoalPush
import it.matteopinna.myroutines.core.goals.GoalSignals
import it.matteopinna.myroutines.core.routine.RoutinePlanCandidate
import it.matteopinna.myroutines.core.routine.RoutineSignals
import it.matteopinna.myroutines.core.routine.RoutineVariant
import it.matteopinna.myroutines.core.rule.RuleContext
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.planner.Availability
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayProfile
import it.matteopinna.myroutines.feature.calendar.domain.planner.RoutineVariantReason
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PlannerViewModelTest : PlannerViewModelFixture() {
    @Test
    fun selectingSuggestedShortVariantShrinksTimelineAndClearsOverload() =
        runTest {
            val now = clock.now().toEpochMilliseconds()
            // Insert a Monday routine at 09:00: SHORT = 20 min, STANDARD = 60 min.
            database.routineQueries.insert(
                id = "r1",
                title = "Mattina",
                kind = "MORNING",
                notes = "",
                days = 1,
                preferred_minute = 540,
                default_variant = "STANDARD",
                position = 0,
                created_at = now,
                updated_at = now,
                repeat_unit = "WEEK",
                repeat_interval = 1,
                anchor_day = null,
                excluded_dates = "",
                completion = "STEPS",
                target_minutes = null,
                weekly_target = null,
                streak_grace = 0,
                trigger_mode = "ALL",
                trigger_conditions = "",
                target_quantity = null,
                quantity_unit = "",
                result_goal = "",
                variant_names = "",
                schedule_history = "",
            )
            database.routineStepQueries.insert(
                id = "s1",
                routine_id = "r1",
                title = "Base",
                is_phase = 0,
                requirement = "MANDATORY",
                minutes = 20,
                variants = 7,
                position = 0,
                created_at = now,
                updated_at = now,
                source_step_id = null,
                condition = "",
            )
            database.routineStepQueries.insert(
                id = "s2",
                routine_id = "r1",
                title = "Extra",
                is_phase = 0,
                requirement = "MANDATORY",
                minutes = 40,
                variants = 6,
                position = 1,
                created_at = now,
                updated_at = now,
                source_step_id = null,
                condition = "",
            )

            // Two tasks due today needing 60 + 40 = 100 min inside 09:00..11:00 (120 min total).
            fun insertTask(id: String, estimate: Long) =
                database.taskQueries.insert(
                    id,
                    null,
                    id,
                    "",
                    "TODO",
                    0,
                    0,
                    day.toString(),
                    0,
                    null,
                    estimate,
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
            insertTask("t1", 60)
            insertTask("t2", 40)

            source.setAvailability(
                DayProfile.NORMAL,
                Availability(LocalTime(9, 0), LocalTime(11, 0), capacityPercent = 100, bufferMinutes = 0),
            )

            val candidate =
                RoutinePlanCandidate(
                    routineId = "r1",
                    title = "Mattina",
                    kind = "MORNING",
                    preferredMinute = 540,
                    defaultVariant = RoutineVariant.STANDARD,
                    variants = mapOf(RoutineVariant.SHORT to 20, RoutineVariant.STANDARD to 60),
                )
            val routineSignals =
                object : RoutineSignals {
                    override fun observePlannedOn(
                        day: LocalDate,
                        context: RuleContext,
                    ): Flow<List<RoutinePlanCandidate>> =
                        flowOf(listOf(candidate))

                    override suspend fun start(routineId: String, variant: RoutineVariant): Outcome<String> =
                        Outcome.Success("run-1")
                }
            val goalSignals =
                object : GoalSignals {
                    override fun observeTaskPushes(): Flow<Map<String, GoalPush>> = flowOf(emptyMap())

                    override fun observeGoalsNeedingTime(): Flow<List<GoalPush>> = flowOf(emptyList())
                }

            val viewModel =
                PlannerViewModel(events, feed, google, source, clock, SystemZoneProvider, goalSignals, routineSignals)
            val collector = backgroundScope.launch { viewModel.state.collect {} }

            val initial = viewModel.state.filterNotNull().first()
            assertEquals(60, initial.plan.freeMinutes)
            assertEquals(40, initial.plan.deficitMinutes)
            val initialRoutine = initial.routines.single()
            assertEquals(RoutineVariant.SHORT, initialRoutine.advice.suggested)
            assertEquals(listOf(RoutineVariantReason.OVERLOAD), initialRoutine.advice.reasons)
            assertEquals(RoutineVariant.STANDARD, initialRoutine.selectedVariant)

            viewModel.selectRoutineVariant("r1", RoutineVariant.SHORT)

            val updated = viewModel.state.filterNotNull().first { it.routines.single().isOverride }
            assertEquals(100, updated.plan.freeMinutes)
            assertEquals(0, updated.plan.deficitMinutes)
            assertEquals(2, updated.plan.blocks.size)
            val routineTimeline = updated.timeline.single { it.ref == ItemRef.Routine("r1") }
            assertEquals(LocalTime(9, 20), routineTimeline.end.time)
            assertTrue(
                updated.routines
                    .single()
                    .advice.differsFromDefault,
            )

            collector.cancel()
        }
}
