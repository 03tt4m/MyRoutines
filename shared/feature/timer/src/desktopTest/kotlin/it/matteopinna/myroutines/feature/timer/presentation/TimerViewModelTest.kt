package it.matteopinna.myroutines.feature.timer.presentation

import it.matteopinna.myroutines.feature.timer.domain.ActivityOutcome
import it.matteopinna.myroutines.feature.timer.domain.FocusMode
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.conflict_busy
import it.matteopinna.myroutines.feature.timer.resources.timer_discarded
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
class TimerViewModelTest : TimerViewModelFixture() {
    @Test
    fun theStopwatchStartsWithoutATarget() =
        runTest {
            val active = viewModel().started(TimerMode.STOPWATCH).active!!

            assertEquals(TimerKind.STOPWATCH, active.kind)
            assertEquals("Studio", active.title)
            assertNull(active.target)
        }

    @Test
    fun theCountdownUsesTheChosenMinutesWithinItsLimits() =
        runTest {
            val viewModel = viewModel()
            viewModel.setup.setCountdownMinutes(0)
            assertEquals(1, viewModel.await { it.setup.countdownMinutes != 25 }.setup.countdownMinutes)
            viewModel.setup.setCountdownMinutes(10_000)
            assertEquals(600, viewModel.await { it.setup.countdownMinutes != 1 }.setup.countdownMinutes)
            viewModel.setup.setCountdownMinutes(10)
            viewModel.await { it.setup.countdownMinutes == 10 }

            val active = viewModel.started(TimerMode.COUNTDOWN).active!!

            assertEquals(TimerKind.COUNTDOWN, active.kind)
            assertEquals(10.minutes, active.target)
        }

    @Test
    fun thePomodoroStartsASeriesWithTheChosenPreset() =
        runTest {
            val viewModel = viewModel()
            val reading = viewModel.await { true }.presets.first { it.mode == FocusMode.READING }
            viewModel.setup.selectPreset(reading)
            viewModel.await { it.preset?.id == reading.id }

            val active = viewModel.started(TimerMode.POMODORO).active!!

            assertEquals(TimerKind.POMODORO_WORK, active.kind)
            assertEquals(30.minutes, active.target)
            assertEquals(1, active.cycle)
            assertNotNull(active.seriesId)
            assertEquals(reading.id, settings.observe(KEY_LAST_PRESET).first())
        }

    @Test
    fun linkingATaskNamesTheSessionUnlessATitleWasTyped() =
        runTest {
            val viewModel = viewModel()
            val task = openTasks.value.single()
            viewModel.setup.selectTask(task)
            assertEquals("Relazione", viewModel.await { it.setup.task != null }.setup.title)
            viewModel.setup.selectTask(null)
            assertEquals("", viewModel.await { it.setup.task == null }.setup.title)

            viewModel.setup.setTitle("Bozza")
            viewModel.setup.selectTask(task)

            assertEquals("Bozza", viewModel.await { it.setup.task != null }.setup.title)
        }

    @Test
    fun pauseAndResumeKeepTheSameSession() =
        runTest {
            val viewModel = viewModel()
            val running = viewModel.started(TimerMode.STOPWATCH).active!!
            clock.advance(5.minutes)

            viewModel.pause(running)
            val paused = viewModel.await { it.active?.isPaused == true }.active!!
            assertEquals(running.id, paused.id)

            viewModel.resume(paused)
            assertEquals(running.id, viewModel.await { it.active?.isPaused == false }.active!!.id)
        }

    @Test
    fun finishingWritesOneEntryAndShowsItsSummary() =
        runTest {
            val viewModel = viewModel()
            val running = viewModel.started(TimerMode.STOPWATCH).active!!
            clock.advance(20.minutes)

            viewModel.finish(running).join()

            viewModel.await { it.active == null }
            assertEquals(20.minutes, entries().single().duration)
            val summary = viewModel.summary.first { it != null }!!
            viewModel.saveSummary(summary, ActivityOutcome.PARTIAL, "a metà", hideFromNowOn = true).join()
            viewModel.summary.first { it == null }
            assertEquals(ActivityOutcome.PARTIAL, entries().single().outcome)
            assertEquals("a metà", entries().single().notes)

            val next = viewModel.started(TimerMode.STOPWATCH, "Altro").active!!
            clock.advance(1.minutes)
            viewModel.finish(next).join()
            runCurrent()
            assertNull(viewModel.summary.value, "the summary was turned off")
        }

    @Test
    fun discardingWritesNothing() =
        runTest {
            val viewModel = viewModel()
            val running = viewModel.started(TimerMode.STOPWATCH).active!!
            clock.advance(20.minutes)

            viewModel.discard(running).join()

            viewModel.await { it.active == null }
            assertTrue(entries().isEmpty())
            assertEquals(Res.string.timer_discarded, viewModel.messages.first().text)
        }

    @Test
    fun aSecondStartIsRefusedWithAMessage() =
        runTest {
            val viewModel = viewModel()
            val first = viewModel.started(TimerMode.STOPWATCH).active!!

            viewModel.start()

            assertEquals(Res.string.conflict_busy, viewModel.messages.first().text)
            assertEquals(
                first.id,
                viewModel.state.value!!
                    .active!!
                    .id,
            )
        }

    @Test
    fun aTaskAskedWhileBusyWaitsAndCanReplaceTheActiveTimer() =
        runTest {
            val viewModel = viewModel()
            val first = viewModel.started(TimerMode.STOPWATCH).active!!
            clock.advance(10.minutes)

            viewModel.prepareForTask("task-1").join()
            assertEquals("task-1", viewModel.await { it.conflict != null }.conflict!!.id)
            viewModel.stopActiveAndStartConflicting().join()

            val state = viewModel.await { it.active != null && it.active.id != first.id }
            assertEquals("task-1", state.active!!.taskId)
            assertEquals("Relazione", state.active.title)
            assertNull(state.conflict)
            assertEquals(10.minutes, entries().single().duration)
        }

    @Test
    fun aTaskAskedWhileIdleFillsTheSetupAndAnUnknownOneIsIgnored() =
        runTest {
            val viewModel = viewModel()

            viewModel.prepareForTask("missing").join()
            assertNull(
                viewModel.state.value!!
                    .setup.task,
            )
            viewModel.prepareForTask("task-1").join()

            val state = viewModel.await { it.setup.task != null }
            assertEquals("Relazione", state.setup.title)
            assertNull(state.active)
        }
}
