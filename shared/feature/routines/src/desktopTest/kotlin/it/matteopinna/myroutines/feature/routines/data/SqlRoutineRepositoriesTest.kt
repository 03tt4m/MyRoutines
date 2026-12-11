package it.matteopinna.myroutines.feature.routines.data

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.routine.RepeatUnit
import it.matteopinna.myroutines.core.routine.RoutineSchedule
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.feature.routines.domain.CompletionRule
import it.matteopinna.myroutines.feature.routines.domain.RunSource
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.StepState
import it.matteopinna.myroutines.feature.routines.domain.StreakRules
import it.matteopinna.myroutines.feature.routines.domain.Variant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

class SqlRoutineRepositoriesTest : SqlRoutineRepositoriesFixture() {
    @Test
    fun savingKeepsStepIdsAndRemovesDroppedSteps() =
        runTest {
            val routine = saved()
            assertEquals(4, routine.steps.size)
            val shower = routine.steps[1]
            val edited = routine.copy(steps = listOf(shower.copy(title = "Doccia veloce"), routine.steps[0]))
            routines.save(edited)

            val reloaded = routines.observe(routine.id).first()!!
            assertEquals(listOf("Doccia veloce", "Bagno"), reloaded.steps.map { it.title })
            assertEquals(shower.id, reloaded.steps.first().id)
        }

    @Test
    fun runCopiesTheVariantAndIgnoresLaterTemplateChanges() =
        runTest {
            val routine = saved()
            val runId = started(routine)
            routines.save(routine.copy(steps = routine.steps.take(2)))

            val run = runs.observe(runId).first()!!
            assertEquals(listOf("Bagno", "Doccia", "Vestirsi"), run.steps.map { it.title })
            assertEquals(RunSource.PLANNED, run.source)
            assertEquals(run.steps[1], run.current)
        }

    @Test
    fun secondRunOfTheSameRoutineIsAConflict() =
        runTest {
            val routine = saved()
            val runId = started(routine)
            val step =
                runs
                    .observe(runId)
                    .first()!!
                    .steps
                    .first { !it.isPhase }
            runs.setStep(runId, step.id, StepState.DONE)
            val again = runs.start(routine.id, Variant.SHORT)
            assertIs<AppError.Conflict>(assertIs<Outcome.Failure>(again).error)
        }

    @Test
    fun aRunWithNothingMarkedCountsAsNeverStarted() =
        runTest {
            val routine = saved()
            val first = started(routine)

            assertTrue(runs.observeActive().first().isEmpty())
            assertTrue(runs.observeHistory(routine.id, 10).first().isEmpty())
            val second = assertIs<Outcome.Success<String>>(runs.start(routine.id, Variant.SHORT)).value

            assertNull(runs.observe(first).first())
            assertEquals(second, runs.observe(second).first()!!.id)
        }

    @Test
    fun finishingWithMandatoryStepsDoneLogsCompletedTimeWithoutPauses() =
        runTest {
            val routine = saved()
            val runId = started(routine, Variant.FULL)
            val run = runs.observe(runId).first()!!
            clock.advance(10.minutes)
            runs.setStep(runId, run.steps[1].id, StepState.DONE)
            runs.pause(runId)
            clock.advance(5.minutes)
            runs.resume(runId)
            clock.advance(6.minutes)
            runs.setStep(runId, run.steps[2].id, StepState.SKIPPED)
            runs.setStep(runId, run.steps[3].id, StepState.DONE)

            assertEquals(RunState.COMPLETED, assertIs<Outcome.Success<RunState>>(runs.finish(runId, "ok")).value)
            assertTrue(runs.observeActive().first().isEmpty())
            val entry =
                database.activityEntryQueries
                    .selectBetween(0, Long.MAX_VALUE)
                    .executeAsList()
                    .single()
            assertEquals("ROUTINE", entry.source)
            assertEquals(routine.id, entry.routine_id)
            assertEquals(16.minutes.inWholeMilliseconds, entry.duration_ms)
            assertEquals(5.minutes.inWholeMilliseconds, entry.pause_ms)
            assertEquals("COMPLETED", entry.outcome)
        }

    @Test
    fun finishingWithMandatoryStepsMissingIsPartial() =
        runTest {
            val routine = saved()
            val runId = started(routine)
            clock.advance(3.minutes)
            assertEquals(RunState.PARTIAL, assertIs<Outcome.Success<RunState>>(runs.finish(runId, "")).value)
        }

    @Test
    fun shortAbandonedRunLeavesNoLedgerEntry() =
        runTest {
            val routine = saved()
            runs.abandon(started(routine))
            assertTrue(
                database.activityEntryQueries
                    .selectBetween(0, Long.MAX_VALUE)
                    .executeAsList()
                    .isEmpty(),
            )
        }

    @Test
    fun skippingTodayRecordsASkippedRunOnce() =
        runTest {
            val routine = saved()
            runs.skipToday(routine.id)
            runs.skipToday(routine.id)
            val today = runs.observeSince(clock.today(TimeZone.currentSystemDefault())).first()
            assertEquals(listOf(RunState.SKIPPED), today.map { it.state })
        }

    @Test
    fun scheduleAndRulesSurviveSavingAndAnUnplannedDayIsSpontaneous() =
        runTest {
            val today = clock.today(TimeZone.currentSystemDefault())
            val schedule =
                RoutineSchedule(
                    unit = RepeatUnit.DAY,
                    interval = 2,
                    anchor = today.plus(DatePeriod(days = 1)),
                    excluded = setOf(today.plus(DatePeriod(days = 3))),
                )
            val rules = StreakRules(grace = 1, weeklyTarget = 3)
            val id =
                assertIs<Outcome.Success<String>>(
                    routines.save(
                        template.copy(
                            schedule = schedule,
                            completion = CompletionRule.TIME,
                            targetMinutes = 20,
                            streakRules = rules,
                        ),
                    ),
                ).value
            val routine = routines.observe(id).first()!!
            assertEquals(schedule, routine.schedule)
            assertEquals(CompletionRule.TIME, routine.completion)
            assertEquals(20, routine.targetMinutes)
            assertEquals(rules, routine.streakRules)
            // Older apps read the days column: a day schedule keeps every weekday there.
            assertEquals(
                127L,
                database.routineQueries
                    .selectById(id)
                    .executeAsOne()
                    .days,
            )
            val run = runs.observe(started(routine)).first()!!
            assertEquals(RunSource.SPONTANEOUS, run.source)
            assertEquals(routine.version, run.templateVersion)
        }
}
