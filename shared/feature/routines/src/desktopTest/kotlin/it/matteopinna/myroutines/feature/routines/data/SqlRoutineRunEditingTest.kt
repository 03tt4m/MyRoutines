package it.matteopinna.myroutines.feature.routines.data

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.routine.RoutineTrigger
import it.matteopinna.myroutines.core.routine.TriggerMode
import it.matteopinna.myroutines.core.rule.RuleCondition
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.feature.routines.domain.CompletionRule
import it.matteopinna.myroutines.feature.routines.domain.RoutineStep
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.StepState
import it.matteopinna.myroutines.feature.routines.domain.Variant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

class SqlRoutineRunEditingTest : SqlRoutineRepositoriesFixture() {
    @Test
    fun timeRuleNeedsTheTargetMinutes() =
        runTest {
            val id =
                assertIs<Outcome.Success<String>>(
                    routines.save(template.copy(completion = CompletionRule.TIME, targetMinutes = 15)),
                ).value
            val runId = started(routines.observe(id).first()!!)
            runs.observe(runId).first()!!.steps.filterNot { it.isPhase }.forEach {
                runs.setStep(runId, it.id, StepState.DONE)
            }
            clock.advance(10.minutes)
            assertEquals(RunState.PARTIAL, assertIs<Outcome.Success<RunState>>(runs.finish(runId, "")).value)
            val invalid = routines.save(template.copy(completion = CompletionRule.TIME, targetMinutes = null))
            assertEquals("target", assertIs<AppError.Validation>(assertIs<Outcome.Failure>(invalid).error).field)
        }

    @Test
    fun changingVariantDuringARunKeepsWhatIsDone() =
        runTest {
            val routine = saved()
            val runId = started(routine)
            val shower = runs.observe(runId).first()!!.steps[1]
            runs.setStep(runId, shower.id, StepState.DONE)
            runs.changeVariant(runId, Variant.FULL)

            val run = runs.observe(runId).first()!!
            assertEquals(Variant.FULL, run.variant)
            assertEquals(listOf("Bagno", "Doccia", "Skincare", "Vestirsi"), run.steps.map { it.title })
            assertEquals(StepState.DONE, run.steps[1].state)
            runs.changeVariant(runId, Variant.SHORT)
            // Skincare is only in FULL: still to do, it goes; the done shower stays.
            assertEquals(
                listOf("Bagno", "Doccia", "Vestirsi"),
                runs
                    .observe(runId)
                    .first()!!
                    .steps
                    .map { it.title },
            )
        }

    @Test
    fun aTemplateChangeUpdatesOnlyTheStepsStillToDo() =
        runTest {
            val routine = saved()
            val runId = started(routine)
            val shower = runs.observe(runId).first()!!.steps[1]
            runs.setStep(runId, shower.id, StepState.DONE)
            val edited =
                routine.copy(
                    steps =
                        routine.steps.map {
                            when (it.title) {
                                "Doccia" -> it.copy(title = "Doccia fredda")
                                "Vestirsi" -> it.copy(title = "Vestirsi bene")
                                else -> it
                            }
                        } + RoutineStep("new-9", "Colazione"),
                )
            routines.save(edited)
            val newVersion = routines.observe(routine.id).first()!!.version
            assertTrue(runs.observe(runId).first()!!.templateVersion!! < newVersion)

            runs.applyTemplate(runId)
            val run = runs.observe(runId).first()!!
            assertEquals(listOf("Bagno", "Doccia", "Vestirsi bene", "Colazione"), run.steps.map { it.title })
            assertEquals(newVersion, run.templateVersion)
        }

    @Test
    fun aDayInThePastCanBeAddedCorrectedAndDeleted() =
        runTest {
            val routine = saved()
            val day = LocalDate(2020, 1, 6)
            val runId = assertIs<Outcome.Success<String>>(runs.recordDone(routine.id, day)).value
            val added = runs.observe(runId).first()!!
            assertEquals(RunState.COMPLETED, added.state)
            assertEquals(day, added.day)
            assertTrue(added.steps.filterNot { it.isPhase }.all { it.state == StepState.DONE })

            runs.correctStep(runId, added.steps[1].id, done = false)
            assertEquals(RunState.PARTIAL, runs.observe(runId).first()!!.state)
            runs.correctOutcome(runId, RunState.SKIPPED)
            assertEquals(RunState.SKIPPED, runs.observe(runId).first()!!.state)

            runs.deleteRun(runId)
            assertNull(runs.observe(runId).first())
            assertTrue(runs.observeHistory(routine.id, 10).first().isEmpty())
        }

    @Test
    fun duplicatingMakesAnIndependentCopy() =
        runTest {
            val routine = saved()
            val copyId = assertIs<Outcome.Success<String>>(routines.duplicate(routine.id, "Mattina (copia)")).value
            val copy = routines.observe(copyId).first()!!
            assertEquals("Mattina (copia)", copy.title)
            assertEquals(routine.steps.map { it.title }, copy.steps.map { it.title })
            assertTrue(copy.steps.none { step -> routine.steps.any { it.id == step.id } })
            routines.save(copy.copy(steps = copy.steps.take(1)))
            assertEquals(
                4,
                routines
                    .observe(routine.id)
                    .first()!!
                    .steps.size,
            )
        }

    @Test
    fun triggerRoundTripsThroughStorageAndRejectsSelfReference() =
        runTest {
            val trigger =
                RoutineTrigger(
                    mode = TriggerMode.ANY,
                    conditions =
                        listOf(
                            RuleCondition.ProfileIs(setOf("RECOVERY", "LOW_TIME")),
                            RuleCondition.EnergyIs(Energy.LOW),
                            RuleCondition.Completed("r9"),
                            RuleCondition.AfterTime(LocalTime(18, 30)),
                        ),
                )
            val id = assertIs<Outcome.Success<String>>(routines.save(template.copy(trigger = trigger))).value
            assertEquals(trigger, routines.observe(id).first()!!.trigger)

            // No trigger stays empty, so existing routines keep following their schedule only.
            val plainId = assertIs<Outcome.Success<String>>(routines.save(template.copy(title = "Sera"))).value
            assertEquals(RoutineTrigger(), routines.observe(plainId).first()!!.trigger)

            // A routine cannot trigger on its own completion.
            val loopId = assertIs<Outcome.Success<String>>(routines.save(template.copy(title = "Loop"))).value
            val selfTrigger = RoutineTrigger(conditions = listOf(RuleCondition.Completed(loopId)))
            assertTrue(routines.save(template.copy(id = loopId, trigger = selfTrigger)) is Outcome.Failure)
        }
}
