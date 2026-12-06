package it.matteopinna.myroutines.feature.timer.data

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.feature.timer.domain.ActivityOutcome
import it.matteopinna.myroutines.feature.timer.domain.FocusMode
import it.matteopinna.myroutines.feature.timer.domain.PomodoroSettings
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset
import it.matteopinna.myroutines.feature.timer.domain.TimerRequest
import it.matteopinna.myroutines.feature.timer.domain.toDraft
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

class SqlTimerRepositoryTest : SqlTimerRepositoryFixture() {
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

    @Test
    fun builtInPresetsAreSeededOnceAndTheLastPomodoroCannotBeDeleted() =
        runTest {
            val seeded = presets.observeAll().first()
            assertEquals(TimerPreset.BUILT_IN.map { it.id }, seeded.map { it.id })
            assertEquals(seeded.size, presets.observeAll().first().size)

            val (plans, pomodoros) = seeded.partition { it.plan != null }
            plans.forEach { assertIs<Outcome.Success<Unit>>(presets.delete(it.id)) }
            pomodoros.dropLast(1).forEach { assertIs<Outcome.Success<Unit>>(presets.delete(it.id)) }
            val last = presets.delete(pomodoros.last().id)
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
}
