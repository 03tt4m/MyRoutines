package it.matteopinna.myroutines.feature.routines.data

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.routine.RoutineSchedule
import it.matteopinna.myroutines.core.routine.RoutineTrigger
import it.matteopinna.myroutines.core.routine.RoutineVariant
import it.matteopinna.myroutines.core.rule.RuleCondition
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineKind
import it.matteopinna.myroutines.feature.routines.domain.RoutineStep
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.StepState
import it.matteopinna.myroutines.feature.routines.domain.Variant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes

class PlannerRoutineSignalsTest : PlannerRoutineSignalsFixture() {
    @Test
    fun exposesAvailableVariantsAndPrefersHabitualDuration() =
        runTest {
            val today = clock.today(TimeZone.currentSystemDefault())
            val nextWeek = today.plus(DatePeriod(days = 7))
            val saved =
                routines.save(
                    Routine(
                        id = "",
                        title = "Studio",
                        kind = RoutineKind.STUDY,
                        schedule = RoutineSchedule(days = setOf(today.dayOfWeek)),
                        preferredTime = LocalTime(9, 0),
                        defaultVariant = Variant.STANDARD,
                        steps =
                            listOf(
                                RoutineStep("new-1", "Ripasso veloce", minutes = 10, variants = Variant.ALL),
                                RoutineStep(
                                    "new-2",
                                    "Esercizi",
                                    minutes = 20,
                                    variants = setOf(Variant.STANDARD, Variant.FULL),
                                ),
                            ),
                    ),
                )
            val routineId = assertIs<Outcome.Success<String>>(saved).value

            // Before history: step estimates apply (SHORT = 10, STANDARD = 30, FULL = 30).
            val initial = signals.observePlannedOn(today, context).first().single()
            assertEquals(10, initial.minutesFor(RoutineVariant.SHORT))
            assertEquals(30, initial.minutesFor(RoutineVariant.STANDARD))
            assertEquals(540, initial.preferredMinute)
            assertFalse(initial.doneOnDay)

            // Record three past completed SHORT runs of 6, 8, 14 minutes -> habitual median is 8.
            val startInstant = clock.now()
            clock.current = startInstant - 3.days
            listOf(6, 8, 14).forEach { mins ->
                val runId = assertIs<Outcome.Success<String>>(runs.start(routineId, Variant.SHORT)).value
                val stepId =
                    runs
                        .observe(runId)
                        .first()!!
                        .steps
                        .single()
                        .id
                assertIs<Outcome.Success<*>>(runs.setStep(runId, stepId, StepState.DONE))
                clock.advance(mins.minutes)
                val finished = assertIs<Outcome.Success<RunState>>(runs.finish(runId, "")).value
                assertEquals(RunState.COMPLETED, finished)
                clock.advance(1.days)
            }
            clock.current = startInstant

            val withHistory = signals.observePlannedOn(today, context).first().single()
            assertEquals(8, withHistory.minutesFor(RoutineVariant.SHORT))
            assertEquals(30, withHistory.minutesFor(RoutineVariant.STANDARD))
            assertTrue(signals.observePlannedOn(nextWeek, context).first().isNotEmpty())
        }

    @Test
    fun startReturnsRunIdAndMarksActiveAndDoneStates() =
        runTest {
            val today = clock.today(TimeZone.currentSystemDefault())
            val routineId =
                assertIs<Outcome.Success<String>>(
                    routines.save(
                        Routine(
                            id = "",
                            title = "Spontanea",
                            steps = listOf(RoutineStep("new-1", "Passo", minutes = 15)),
                        ),
                    ),
                ).value

            // Unscheduled routine is absent until started.
            assertTrue(signals.observePlannedOn(today, context).first().isEmpty())

            val runId = assertIs<Outcome.Success<String>>(signals.start(routineId, RoutineVariant.SHORT)).value
            // Nothing marked yet: it counts as never started.
            assertTrue(signals.observePlannedOn(today, context).first().isEmpty())
            val step =
                runs
                    .observe(runId)
                    .first()!!
                    .steps
                    .single()
            runs.setStep(runId, step.id, StepState.DONE)
            val active = signals.observePlannedOn(today, context).first().single()
            assertEquals(runId, active.activeRunId)
            assertEquals(RoutineVariant.SHORT, active.activeVariant)
            assertFalse(active.doneOnDay)

            clock.advance(5.minutes)
            assertIs<Outcome.Success<*>>(runs.finish(runId, ""))

            // Recreate scheduled routine to verify doneOnDay after completion.
            val scheduledId =
                assertIs<Outcome.Success<String>>(
                    routines.save(
                        Routine(
                            id = "",
                            title = "Mattina",
                            schedule = RoutineSchedule(days = setOf(today.dayOfWeek)),
                            steps = listOf(RoutineStep("new-1", "Passo", minutes = 10)),
                        ),
                    ),
                ).value
            val scheduledRun =
                assertIs<Outcome.Success<String>>(
                    signals.start(scheduledId, RoutineVariant.STANDARD),
                ).value
            clock.advance(5.minutes)
            assertIs<Outcome.Success<*>>(runs.finish(scheduledRun, ""))
            assertTrue(
                signals
                    .observePlannedOn(today, context)
                    .first()
                    .single { it.routineId == scheduledId }
                    .doneOnDay,
            )
        }

    @Test
    fun triggeredRoutineIsPlannedOnlyWhenTheProfileMatches() =
        runTest {
            val today = clock.today(TimeZone.currentSystemDefault())
            val id =
                assertIs<Outcome.Success<String>>(
                    routines.save(
                        Routine(
                            id = "",
                            title = "Recupero",
                            trigger =
                                RoutineTrigger(
                                    conditions = listOf(RuleCondition.ProfileIs(setOf("RECOVERY"))),
                                ),
                            steps = listOf(RoutineStep("new-1", "Passo", minutes = 10)),
                        ),
                    ),
                ).value

            // Unscheduled: absent with a non-matching profile, present when the profile matches.
            assertTrue(signals.observePlannedOn(today, context.copy(profile = "NORMAL")).first().isEmpty())
            val planned = signals.observePlannedOn(today, context.copy(profile = "RECOVERY")).first().single()
            assertEquals(id, planned.routineId)
        }
}
