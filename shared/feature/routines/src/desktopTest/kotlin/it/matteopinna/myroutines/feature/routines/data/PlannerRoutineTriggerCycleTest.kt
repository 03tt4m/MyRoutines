package it.matteopinna.myroutines.feature.routines.data

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.routine.RoutineTrigger
import it.matteopinna.myroutines.core.rule.RuleCondition
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineStep
import it.matteopinna.myroutines.feature.routines.domain.Variant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

class PlannerRoutineTriggerCycleTest : PlannerRoutineSignalsFixture() {
    @Test
    fun triggerCycleIsSuppressedEvenWhenADependencyCompleted() =
        runTest {
            val today = clock.today(TimeZone.currentSystemDefault())

            val aId =
                assertIs<Outcome.Success<String>>(
                    routines.save(
                        Routine(
                            id = "",
                            title = "A",
                            steps = listOf(RoutineStep("new-1", "Passo", minutes = 10)),
                        ),
                    ),
                ).value
            val bId =
                assertIs<Outcome.Success<String>>(
                    routines.save(
                        Routine(
                            id = "",
                            title = "B",
                            steps = listOf(RoutineStep("new-1", "Passo", minutes = 10)),
                        ),
                    ),
                ).value
            // A triggers on B and B triggers on A: a cycle that must not fire.
            routines.save(
                Routine(
                    id = aId,
                    title = "A",
                    trigger = RoutineTrigger(conditions = listOf(RuleCondition.Completed(bId))),
                    steps = listOf(RoutineStep("new-1", "Passo", minutes = 10)),
                ),
            )
            routines.save(
                Routine(
                    id = bId,
                    title = "B",
                    trigger = RoutineTrigger(conditions = listOf(RuleCondition.Completed(aId))),
                    steps = listOf(RoutineStep("new-1", "Passo", minutes = 10)),
                ),
            )

            // Complete B today: without the cycle guard A would fire, but the cycle suppresses both.
            val runId = assertIs<Outcome.Success<String>>(runs.start(bId, Variant.STANDARD)).value
            clock.advance(5.minutes)
            assertIs<Outcome.Success<*>>(runs.finish(runId, ""))

            assertTrue(signals.observePlannedOn(today, context).first().isEmpty())
        }
}
