package it.matteopinna.myroutines.feature.routines.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.routine.RoutineSchedule
import it.matteopinna.myroutines.core.routine.RoutineTrigger
import it.matteopinna.myroutines.core.routine.RoutineVariant
import it.matteopinna.myroutines.core.rule.RuleCondition
import it.matteopinna.myroutines.core.rule.RuleContext
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineKind
import it.matteopinna.myroutines.feature.routines.domain.RoutineStep
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.StepState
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
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private class SignalsFakeClock(
    var current: Instant,
) : Clock {
    override fun now(): Instant = current

    fun advance(by: Duration) {
        current += by
    }
}

class PlannerRoutineSignalsTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
    private val clock = SignalsFakeClock(Instant.fromEpochMilliseconds(1_800_000_000_000))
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
    private val signals = PlannerRoutineSignals(routines, runs, clock, SystemZoneProvider)
    private val context = RuleContext(now = LocalTime(12, 0))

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
