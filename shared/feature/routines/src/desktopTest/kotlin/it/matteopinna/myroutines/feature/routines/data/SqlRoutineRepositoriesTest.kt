package it.matteopinna.myroutines.feature.routines.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.routine.RepeatUnit
import it.matteopinna.myroutines.core.routine.RoutineSchedule
import it.matteopinna.myroutines.core.routine.RoutineTrigger
import it.matteopinna.myroutines.core.routine.TriggerMode
import it.matteopinna.myroutines.core.rule.RuleCondition
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.feature.routines.domain.CompletionRule
import it.matteopinna.myroutines.feature.routines.domain.Requirement
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineStep
import it.matteopinna.myroutines.feature.routines.domain.RunSource
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.StepState
import it.matteopinna.myroutines.feature.routines.domain.StreakRules
import it.matteopinna.myroutines.feature.routines.domain.Variant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private class FakeClock(
    var current: Instant,
) : Clock {
    override fun now(): Instant = current

    fun advance(by: Duration) {
        current += by
    }
}

class SqlRoutineRepositoriesTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
    private val clock = FakeClock(Instant.fromEpochMilliseconds(1_800_000_000_000))
    private val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    private val outbox = DeviceIdentityFactory.outbox(database, ids, clock)
    private val payloads = RoutinePayloads(outbox)
    private val routines = SqlRoutineRepository(database, payloads, ids, clock, dispatchers)
    private val runs =
        SqlRunRepository(
            database,
            outbox,
            payloads,
            ActivityLedger(database, outbox, ids, clock),
            routines,
            ids,
            clock,
            SystemZoneProvider,
            dispatchers,
        )

    private val template =
        Routine(
            id = "",
            title = "Mattina",
            schedule = RoutineSchedule(days = setOf(clock.today(TimeZone.currentSystemDefault()).dayOfWeek)),
            steps =
                listOf(
                    RoutineStep("new-1", "Bagno", isPhase = true),
                    RoutineStep("new-2", "Doccia", minutes = 10),
                    RoutineStep(
                        "new-3",
                        "Skincare",
                        requirement = Requirement.OPTIONAL,
                        variants = setOf(Variant.FULL),
                    ),
                    RoutineStep("new-4", "Vestirsi", minutes = 5),
                ),
        )

    private suspend fun saved(): Routine {
        val id = assertIs<Outcome.Success<String>>(routines.save(template)).value
        return routines.observe(id).first()!!
    }

    private suspend fun started(routine: Routine, variant: Variant = Variant.STANDARD): String =
        assertIs<Outcome.Success<String>>(runs.start(routine.id, variant)).value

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
            started(routine)
            val again = runs.start(routine.id, Variant.SHORT)
            assertIs<AppError.Conflict>(assertIs<Outcome.Failure>(again).error)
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
    fun stepAddedDuringARunIsOptionalAndOnlyInThatRun() =
        runTest {
            val routine = saved()
            val runId = started(routine)
            runs.addStep(runId, "Annaffiare le piante")
            val run = runs.observe(runId).first()!!
            assertEquals(Requirement.OPTIONAL, run.steps.last().requirement)
            assertEquals(
                4,
                routines
                    .observe(routine.id)
                    .first()!!
                    .steps.size,
            )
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
    fun removedMovedAndAddedStepsGoToTheTemplateOnlyWhenAsked() =
        runTest {
            val routine = saved()
            val runId = started(routine)
            val before = runs.observe(runId).first()!!
            runs.removeStep(runId, before.steps[1].id)
            runs.moveStep(runId, before.steps[2].id, -1)
            runs.addStep(runId, "Acqua")
            assertEquals(
                4,
                routines
                    .observe(routine.id)
                    .first()!!
                    .steps.size,
            )
            val run = runs.observe(runId).first()!!
            assertEquals(listOf("Vestirsi", "Bagno", "Acqua"), run.steps.map { it.title })
            assertEquals(listOf("Doccia"), run.removed.map { it.title })

            runs.saveToTemplate(runId)
            val saved = routines.observe(routine.id).first()!!
            // Skincare is only in FULL: it keeps its place among the run's steps.
            assertEquals(listOf("Vestirsi", "Skincare", "Bagno", "Acqua"), saved.steps.map { it.title })
            val water =
                runs
                    .observe(runId)
                    .first()!!
                    .steps
                    .last()
            assertEquals(saved.steps.last().id, water.stepId)
            assertEquals(saved.version, runs.observe(runId).first()!!.templateVersion)
        }

    @Test
    fun aDoneStepCannotBeRemoved() =
        runTest {
            val routine = saved()
            val runId = started(routine)
            val shower = runs.observe(runId).first()!!.steps[1]
            runs.setStep(runId, shower.id, StepState.DONE)
            runs.removeStep(runId, shower.id)
            assertEquals(
                3,
                runs
                    .observe(runId)
                    .first()!!
                    .steps.size,
            )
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

    @Test
    fun reminderSourceIncludesTriggeredRoutineOnlyWhenDue() =
        runTest {
            val today = clock.today(TimeZone.currentSystemDefault())
            val earlyId =
                assertIs<Outcome.Success<String>>(
                    routines.save(
                        Routine(
                            id = "",
                            title = "Presto",
                            trigger = RoutineTrigger(conditions = listOf(RuleCondition.AfterTime(LocalTime(0, 0)))),
                            steps = listOf(RoutineStep("new-1", "Passo", minutes = 10)),
                        ),
                    ),
                ).value
            val lateId =
                assertIs<Outcome.Success<String>>(
                    routines.save(
                        Routine(
                            id = "",
                            title = "Tardi",
                            trigger =
                                RoutineTrigger(
                                    conditions = listOf(RuleCondition.AfterTime(LocalTime(23, 59))),
                                ),
                            steps = listOf(RoutineStep("new-1", "Passo", minutes = 10)),
                        ),
                    ),
                ).value

            val occurrences =
                RoutineReminderSource(
                    routines,
                    runs,
                    clock,
                    SystemZoneProvider,
                ).occurrences(setOf(earlyId, lateId), today, today)
            assertEquals(listOf("Presto"), occurrences.map { it.title })
        }
}
