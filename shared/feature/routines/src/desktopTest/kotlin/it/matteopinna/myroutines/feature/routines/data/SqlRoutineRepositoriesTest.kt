package it.matteopinna.myroutines.feature.routines.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.feature.routines.domain.Requirement
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineStep
import it.matteopinna.myroutines.feature.routines.domain.RunSource
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.StepState
import it.matteopinna.myroutines.feature.routines.domain.Variant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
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
            ids,
            clock,
            dispatchers,
        )

    private val template =
        Routine(
            id = "",
            title = "Mattina",
            days = setOf(clock.today().dayOfWeek),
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
            val today = runs.observeSince(clock.today()).first()
            assertEquals(listOf(RunState.SKIPPED), today.map { it.state })
        }
}
