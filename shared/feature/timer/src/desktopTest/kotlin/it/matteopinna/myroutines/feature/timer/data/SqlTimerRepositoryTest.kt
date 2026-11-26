package it.matteopinna.myroutines.feature.timer.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.feature.timer.domain.ActivityOutcome
import it.matteopinna.myroutines.feature.timer.domain.FocusMode
import it.matteopinna.myroutines.feature.timer.domain.InterruptionCategory
import it.matteopinna.myroutines.feature.timer.domain.PomodoroSettings
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset
import it.matteopinna.myroutines.feature.timer.domain.TimerRequest
import it.matteopinna.myroutines.feature.timer.domain.toDraft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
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

class SqlTimerRepositoryTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
    private val clock = FakeClock(Instant.fromEpochMilliseconds(1_800_000_000_000))
    private val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    private val outbox = DeviceIdentityFactory.outbox(database, ids, clock)
    private val ledger = LedgerWriter(ActivityLedger(database, outbox, ids, clock))
    private val presets = SqlPresetRepository(database, outbox, ids, clock, dispatchers)
    private val timer = SqlTimerRepository(database, outbox, ledger, presets, ids, clock, dispatchers)
    private val activities = SqlActivityRepository(database, outbox, ledger, ids, clock, dispatchers)
    private val start = clock.current

    private suspend fun dayEntries() = activities.observeBetween(start - 1.days, start + 1.days).first()

    private suspend fun startTimer(request: TimerRequest): String =
        assertIs<Outcome.Success<String>>(
            timer.start(request),
        ).value

    @Test
    fun stopwatchWithPauseLogsOnlyRunningTime() =
        runTest {
            val id = startTimer(TimerRequest(TimerKind.STOPWATCH, "Studio", null, null))
            clock.advance(10.minutes)
            timer.pause(id)
            clock.advance(5.minutes)
            timer.resume(id)
            clock.advance(20.minutes)
            timer.finish(id)

            assertNull(timer.observeActive().first())
            val entry = dayEntries().single()
            assertEquals(30.minutes, entry.duration)
            assertEquals(5.minutes, entry.pause)
            assertEquals(start, entry.startedAt)
            assertEquals(ActivityOutcome.COMPLETED, entry.outcome)
        }

    @Test
    fun onlyOneActiveTimer() =
        runTest {
            startTimer(TimerRequest(TimerKind.STOPWATCH, "A", null, null))
            val second = timer.start(TimerRequest(TimerKind.STOPWATCH, "B", null, null))
            assertIs<AppError.Conflict>(assertIs<Outcome.Failure>(second).error)
        }

    @Test
    fun countdownSettledLateEndsAtItsTarget() =
        runTest {
            startTimer(TimerRequest(TimerKind.COUNTDOWN, "Bucato", null, 15.minutes))
            // The app was closed: it notices two hours later, but the countdown ended after 15 minutes.
            clock.advance(120.minutes)
            timer.settle(clock.now())

            assertNull(timer.observeActive().first())
            val entry = dayEntries().single()
            assertEquals(15.minutes, entry.duration)
            assertEquals(start + 15.minutes, entry.endedAt)
        }

    @Test
    fun timerSurvivesARestart() =
        runTest {
            val id = startTimer(TimerRequest(TimerKind.STOPWATCH, "Codice", null, null))
            clock.advance(42.minutes)
            val reopened = SqlTimerRepository(database, outbox, ledger, presets, ids, clock, dispatchers)
            val active = reopened.observeActive().first()!!
            assertEquals(id, active.id)
            assertEquals(42.minutes, active.elapsedAt(clock.now()))
        }

    @Test
    fun startingTheBreakLogsWorkAndStartsTheBreak() =
        runTest {
            val settings = PomodoroSettings()
            val work = startTimer(TimerRequest(TimerKind.POMODORO_WORK, "Tesi", null, settings.work, "series", 1))
            clock.advance(27.minutes)
            timer.startBreak(work)

            val active = timer.observeActive().first()!!
            assertEquals(TimerKind.POMODORO_BREAK, active.kind)
            assertEquals("series", active.seriesId)
            val entry = dayEntries().single()
            assertEquals(27.minutes, entry.duration)
            assertEquals(ActivityOutcome.COMPLETED, entry.outcome)

            clock.advance(10.minutes)
            timer.settle(clock.now())
            assertNull(timer.observeActive().first())
            assertEquals(TimerKind.POMODORO_BREAK, timer.observeLastEnded().first()!!.kind)
            assertEquals(1, dayEntries().size, "breaks are not activity")
        }

    @Test
    fun discardedTimerLeavesNoEntry() =
        runTest {
            val id = startTimer(TimerRequest(TimerKind.STOPWATCH, "Errore", null, null))
            clock.advance(3.minutes)
            timer.discard(id)
            assertTrue(dayEntries().isEmpty())
        }

    @Test
    fun correctionKeepsTheOriginalValues() =
        runTest {
            val id = startTimer(TimerRequest(TimerKind.STOPWATCH, "Lettura", null, null))
            clock.advance(50.minutes)
            timer.finish(id)
            val entry = dayEntries().single()

            val corrected = entry.toDraft().copy(endedAt = entry.startedAt + 40.minutes)
            assertIs<Outcome.Success<Unit>>(activities.correct(entry.id, corrected, "dimenticato acceso"))

            val updated = dayEntries().single()
            assertEquals(40.minutes, updated.duration)
            assertTrue(updated.corrected)
            val history =
                database.activityCorrectionQueries
                    .selectForActivity(entry.id)
                    .executeAsList()
                    .single()
            assertEquals(50.minutes.inWholeMilliseconds, history.old_duration_ms)
            assertEquals("dimenticato acceso", history.reason)
        }

    @Test
    fun savingWithoutTimeChangesRecordsNoCorrection() =
        runTest {
            val id = startTimer(TimerRequest(TimerKind.STOPWATCH, "Lettura", null, null))
            clock.advance(20.minutes)
            timer.finish(id)
            val entry = dayEntries().single()
            activities.correct(entry.id, entry.toDraft().copy(notes = "capitolo 3"), null)
            val updated = dayEntries().single()
            assertEquals("capitolo 3", updated.notes)
            assertEquals(false, updated.corrected)
        }

    private suspend fun autoPreset(autoBreak: Boolean, autoWork: Boolean): TimerPreset {
        val id =
            assertIs<Outcome.Success<String>>(
                presets.save(TimerPreset("", "Prova", FocusMode.CUSTOM, 25, 5, 15, 4, autoBreak, autoWork)),
            ).value
        return presets.get(id)
    }

    private fun pomodoro(preset: TimerPreset) =
        TimerRequest(
            kind = TimerKind.POMODORO_WORK,
            title = "Tesi",
            taskId = null,
            target = preset.settings.work,
            seriesId = "series",
            cycle = 1,
            presetId = preset.id,
            autoEnd = preset.autoStartBreak,
        )

    @Test
    fun builtInPresetsAreSeededOnceAndTheLastCannotBeDeleted() =
        runTest {
            val seeded = presets.observeAll().first()
            assertEquals(TimerPreset.BUILT_IN.map { it.id }, seeded.map { it.id })
            assertEquals(seeded.size, presets.observeAll().first().size)

            seeded.dropLast(1).forEach { assertIs<Outcome.Success<Unit>>(presets.delete(it.id)) }
            val last = presets.delete(seeded.last().id)
            assertIs<AppError.Conflict>(assertIs<Outcome.Failure>(last).error)
        }

    @Test
    fun invalidPresetIsRejected() =
        runTest {
            val outcome = presets.save(TimerPreset("", " ", FocusMode.STUDY, 25, 5, 15, 4))
            assertIs<AppError.Validation>(assertIs<Outcome.Failure>(outcome).error)
        }

    @Test
    fun automaticBreakStartsExactlyWhenWorkEnds() =
        runTest {
            val preset = autoPreset(autoBreak = true, autoWork = false)
            startTimer(pomodoro(preset))
            clock.advance(27.minutes)
            timer.settle(clock.now())

            val pause = timer.observeActive().first()!!
            assertEquals(TimerKind.POMODORO_BREAK, pause.kind)
            assertEquals(start + 25.minutes, pause.startedAt)
            assertEquals(2.minutes, pause.elapsedAt(clock.now()))
            assertEquals(25.minutes, dayEntries().single().duration)
        }

    @Test
    fun automaticNextWorkStartsOnlyWhenNoticedInTime() =
        runTest {
            val preset = autoPreset(autoBreak = true, autoWork = true)
            startTimer(pomodoro(preset))
            // Noticed right away: work, break and next work chain without gaps.
            clock.advance(31.minutes)
            timer.settle(clock.now())
            val next = timer.observeActive().first()!!
            assertEquals(TimerKind.POMODORO_WORK, next.kind)
            assertEquals(start + 30.minutes, next.startedAt)
            assertEquals(2, next.cycle)

            // Noticed hours later: the break ends but no work is invented.
            clock.advance(3 * 60.minutes)
            timer.settle(clock.now())
            assertNull(timer.observeActive().first())
            assertEquals(2, dayEntries().size)
        }

    @Test
    fun interruptionsAreCountedInTheLedger() =
        runTest {
            val id = startTimer(TimerRequest(TimerKind.STOPWATCH, "Studio", null, null))
            clock.advance(10.minutes)
            timer.pause(id)
            timer.markInterruption(id, InterruptionCategory.PHONE, null)
            // Changing the answer during the same pause edits the same interruption.
            timer.markInterruption(id, InterruptionCategory.PEOPLE, null)
            clock.advance(2.minutes)
            timer.resume(id)
            clock.advance(5.minutes)
            timer.pause(id)
            timer.markInterruption(id, InterruptionCategory.NOTIFICATIONS, null)
            timer.resume(id)

            val active = timer.observeActive().first()!!
            assertEquals(
                listOf(InterruptionCategory.PEOPLE, InterruptionCategory.NOTIFICATIONS),
                active.interruptions.map { it.category },
            )
            assertTrue(active.interruptions.all { it.endedAt != null })

            timer.updateNotes(id, "capitolo 2")
            timer.finish(id)
            val entry = dayEntries().single()
            assertEquals(2, entry.interruptions)
            assertEquals("capitolo 2", entry.notes)
        }

    @Test
    fun forgottenTimerEndsAtTheChosenTime() =
        runTest {
            val id = startTimer(TimerRequest(TimerKind.STOPWATCH, "Lettura", null, null))
            clock.advance(5 * 60.minutes)
            assertTrue(timer.observeActive().first()!!.looksForgotten(clock.now()))

            val tooEarly = timer.finishAt(id, start - 1.minutes)
            assertIs<Outcome.Failure>(tooEarly)
            val inFuture = timer.finishAt(id, clock.now() + 1.minutes)
            assertIs<Outcome.Failure>(inFuture)

            val activityId = assertIs<Outcome.Success<String?>>(timer.finishAt(id, start + 45.minutes)).value
            val entry = dayEntries().single()
            assertEquals(activityId, entry.id)
            assertEquals(45.minutes, entry.duration)
        }

    @Test
    fun shortSessionsDoNotLookForgotten() =
        runTest {
            startTimer(TimerRequest(TimerKind.STOPWATCH, "Codice", null, null))
            clock.advance(3 * 60.minutes)
            assertEquals(false, timer.observeActive().first()!!.looksForgotten(clock.now()))
        }
}
