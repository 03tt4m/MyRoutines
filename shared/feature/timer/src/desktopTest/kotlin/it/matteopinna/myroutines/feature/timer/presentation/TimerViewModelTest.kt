package it.matteopinna.myroutines.feature.timer.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.feature.timer.data.LedgerWriter
import it.matteopinna.myroutines.feature.timer.data.SqlActivityRepository
import it.matteopinna.myroutines.feature.timer.data.SqlPresetRepository
import it.matteopinna.myroutines.feature.timer.data.SqlTimerRepository
import it.matteopinna.myroutines.feature.timer.domain.ActivityOutcome
import it.matteopinna.myroutines.feature.timer.domain.FocusMode
import it.matteopinna.myroutines.feature.timer.domain.TaskOption
import it.matteopinna.myroutines.feature.timer.domain.TaskOptions
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.conflict_busy
import it.matteopinna.myroutines.feature.timer.resources.error_forgotten_time
import it.matteopinna.myroutines.feature.timer.resources.preset_keep_one
import it.matteopinna.myroutines.feature.timer.resources.timer_discarded
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import java.util.Properties
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private class MutableClock(
    var current: Instant,
) : Clock {
    override fun now(): Instant = current

    fun advance(by: Duration) {
        current += by
    }
}

private class MemoryStore : KeyValueStore {
    private val values = MutableStateFlow(emptyMap<String, String>())

    override fun observe(key: String): Flow<String?> = values.map { it[key] }

    override suspend fun put(key: String, value: String) {
        values.value += key to value
    }
}

/** Characterization of the screen state as it behaves today, before the ViewModel is split. */
@OptIn(ExperimentalCoroutinesApi::class)
class TimerViewModelTest {
    private val zone = TimeZone.currentSystemDefault()

    /** A mid January day, far from the clock changes. */
    private val day = LocalDate(2027, 1, 15)
    private val clock = MutableClock(LocalDateTime(day, LocalTime(10, 0)).toInstant(zone))
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
    private val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    private val outbox = DeviceIdentityFactory.outbox(database, ids, clock)
    private val ledger = LedgerWriter(ActivityLedger(database, outbox, ids, clock))
    private val presets = SqlPresetRepository(database, outbox, ids, clock, dispatchers)
    private val timer = SqlTimerRepository(database, outbox, ledger, presets, ids, clock, dispatchers)
    private val activities = SqlActivityRepository(database, outbox, ledger, ids, clock, dispatchers)
    private val openTasks = MutableStateFlow(listOf(TaskOption("task-1", "Relazione", isSubtask = false)))
    private val taskOptions =
        object : TaskOptions {
            override fun observeOpen(): Flow<List<TaskOption>> = openTasks
        }
    private val settings = MemoryStore()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        driver.close()
    }

    private suspend fun TestScope.viewModel(): TimerViewModel {
        val viewModel =
            TimerViewModel(timer, activities, presets, taskOptions, settings, ids, clock, SystemZoneProvider)
        viewModel.state.launchIn(backgroundScope)
        viewModel.summary.launchIn(backgroundScope)
        viewModel.await { it.presets.isNotEmpty() }
        return viewModel
    }

    private suspend fun TimerViewModel.await(condition: (TimerUiState) -> Boolean): TimerUiState =
        state.first { it != null && condition(it) }!!

    private suspend fun TimerViewModel.started(mode: TimerMode, title: String = "Studio"): TimerUiState {
        selectMode(mode)
        setTitle(title)
        await { it.setup.mode == mode && it.setup.title == title }
        start()
        return await { it.active != null }
    }

    private suspend fun entries() =
        activities.observeBetween(clock.current - 2.days, clock.current + 1.days).first()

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
            viewModel.setCountdownMinutes(0)
            assertEquals(1, viewModel.await { it.setup.countdownMinutes != 25 }.setup.countdownMinutes)
            viewModel.setCountdownMinutes(10_000)
            assertEquals(600, viewModel.await { it.setup.countdownMinutes != 1 }.setup.countdownMinutes)
            viewModel.setCountdownMinutes(10)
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
            viewModel.selectPreset(reading)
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
            viewModel.selectTask(task)
            assertEquals("Relazione", viewModel.await { it.setup.task != null }.setup.title)
            viewModel.selectTask(null)
            assertEquals("", viewModel.await { it.setup.task == null }.setup.title)

            viewModel.setTitle("Bozza")
            viewModel.selectTask(task)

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

            viewModel.savePreset(TimerPreset("", "Disegno", FocusMode.CUSTOM, 40, 8, 20, 3)) { saved = true }.join()
            val mine = viewModel.await { it.preset?.name == "Disegno" }.preset!!
            assertTrue(saved)

            val others =
                viewModel.state.value!!
                    .presets
                    .filter { it.id != mine.id }
            others.forEach { viewModel.deletePreset(it) {}.join() }
            viewModel.await { it.presets.size == 1 }
            var deleted = false
            viewModel.deletePreset(mine) { deleted = true }.join()

            assertEquals(Res.string.preset_keep_one, viewModel.messages.first().text)
            assertEquals(false, deleted)
        }
}
