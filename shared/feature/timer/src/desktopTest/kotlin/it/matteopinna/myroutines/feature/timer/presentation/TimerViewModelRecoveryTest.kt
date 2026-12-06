package it.matteopinna.myroutines.feature.timer.presentation

import it.matteopinna.myroutines.feature.timer.domain.FocusMode
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.error_forgotten_time
import it.matteopinna.myroutines.feature.timer.resources.preset_keep_one
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
class TimerViewModelRecoveryTest : TimerViewModelFixture() {
    @Test
    fun afterTheBreakTheNextPomodoroIsOfferedAndCanBeStartedOrClosed() =
        runTest {
            val viewModel = viewModel()
            val work = viewModel.started(TimerMode.POMODORO).active!!
            clock.advance(25.minutes)

            viewModel.startBreak(work).join()
            val pause = viewModel.await { it.active?.kind == TimerKind.POMODORO_BREAK }.active!!
            clock.advance(5.minutes)
            viewModel.finish(pause).join()

            val offered = viewModel.await { it.active == null && it.next != null }
            assertEquals(2, offered.nextCycle)
            viewModel.startNextPomodoro()
            val second = viewModel.await { it.active?.kind == TimerKind.POMODORO_WORK }.active!!
            assertEquals(work.seriesId, second.seriesId)
            assertEquals(2, second.cycle)

            clock.advance(25.minutes)
            viewModel.startBreak(second).join()
            val secondPause = viewModel.await { it.active?.kind == TimerKind.POMODORO_BREAK }.active!!
            clock.advance(5.minutes)
            viewModel.finish(secondPause).join()
            viewModel.await { it.active == null && it.next != null }
            viewModel.endSeries()

            assertNull(viewModel.await { it.next == null }.active)
        }

    @Test
    fun aForgottenTimerEndsAtTheTimeTheUserGives() =
        runTest {
            val viewModel = viewModel()
            val running = viewModel.started(TimerMode.STOPWATCH).active!!
            viewModel.dismissForgotten(running)
            assertTrue(viewModel.await { it.forgottenDismissed }.forgottenDismissed)
            val end = clock.current + 1.hours
            clock.advance(5.hours)

            viewModel.finishForgottenAt(running, end.toLocalDateTime(zone).time).join()

            viewModel.await { it.active == null }
            assertEquals(1.hours, entries().single().duration)
        }

    @Test
    fun aForgottenTimerAcrossMidnightEndsYesterday() =
        runTest {
            clock.current = LocalDateTime(day, LocalTime(23, 0)).toInstant(zone)
            val viewModel = viewModel()
            val running = viewModel.started(TimerMode.STOPWATCH).active!!
            clock.advance(2.hours)

            viewModel.finishForgottenAt(running, LocalTime(23, 30)).join()

            viewModel.await { it.active == null }
            assertEquals(30.minutes, entries().single().duration)
        }

    @Test
    fun aForgottenEndBeforeTheStartIsRefused() =
        runTest {
            val viewModel = viewModel()
            val running = viewModel.started(TimerMode.STOPWATCH).active!!
            clock.advance(1.hours)

            viewModel.finishForgottenAt(running, LocalTime(9, 0)).join()

            assertEquals(Res.string.error_forgotten_time, viewModel.messages.first().text)
            assertEquals(
                running.id,
                viewModel.state.value!!
                    .active!!
                    .id,
            )
        }

    @Test
    fun notesAreSavedOnlyAfterTypingStops() =
        runTest {
            val viewModel = viewModel()
            val running = viewModel.started(TimerMode.STOPWATCH).active!!

            viewModel.updateNotes(running, "pri")
            advanceTimeBy(300)
            viewModel.updateNotes(running, "prima riga")
            advanceTimeBy(300)
            assertEquals("", timer.observeActive().first()!!.notes)
            advanceTimeBy(300)
            runCurrent()

            assertEquals("prima riga", timer.observeActive().first()!!.notes)
        }

    @Test
    fun aSavedPresetIsSelectedAndTheLastOneCannotBeDeleted() =
        runTest {
            val viewModel = viewModel()
            var saved = false

            viewModel.setup
                .savePreset(
                    TimerPreset("", "Disegno", FocusMode.CUSTOM, 40, 8, 20, 3),
                ) { saved = true }
                .join()
            val mine = viewModel.await { it.preset?.name == "Disegno" }.preset!!
            assertTrue(saved)

            val others =
                viewModel.state.value!!
                    .presets
                    .filter { it.id != mine.id }
            others.forEach { viewModel.setup.deletePreset(it) {}.join() }
            viewModel.await { it.presets.size == 1 }
            var deleted = false
            viewModel.setup.deletePreset(mine) { deleted = true }.join()

            assertEquals(Res.string.preset_keep_one, viewModel.messages.first().text)
            assertEquals(false, deleted)
        }
}
