package it.matteopinna.myroutines.feature.timer.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.feature.timer.data.LedgerWriter
import it.matteopinna.myroutines.feature.timer.data.SqlActivityRepository
import it.matteopinna.myroutines.feature.timer.data.SqlPresetRepository
import it.matteopinna.myroutines.feature.timer.data.SqlTimerRepository
import it.matteopinna.myroutines.feature.timer.domain.TaskOption
import it.matteopinna.myroutines.feature.timer.domain.TaskOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import java.util.Properties
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.time.Duration.Companion.days

/** Characterization of the screen state as it behaves today, before the ViewModel is split. */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class TimerViewModelFixture {
    internal val zone = TimeZone.currentSystemDefault()

    /** A mid January day, far from the clock changes. */
    internal val day = LocalDate(2027, 1, 15)

    internal val clock = MutableClock(LocalDateTime(day, LocalTime(10, 0)).toInstant(zone))

    internal val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)

    internal val database = MyRoutinesDatabase(driver)

    internal var counter = 0

    internal val ids = IdGenerator { "id-${++counter}" }

    internal val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)

    internal val outbox = DeviceIdentityFactory.outbox(database, ids, clock)

    internal val ledger = LedgerWriter(ActivityLedger(database, outbox, ids, clock))

    internal val presets = SqlPresetRepository(database, outbox, ids, clock, dispatchers)

    internal val timer = SqlTimerRepository(database, outbox, ledger, presets, ids, clock, dispatchers)

    internal val activities = SqlActivityRepository(database, outbox, ledger, ids, clock, dispatchers)

    internal val openTasks = MutableStateFlow(listOf(TaskOption("task-1", "Relazione", isSubtask = false)))

    internal val taskOptions =
        object : TaskOptions {
            override fun observeOpen(): Flow<List<TaskOption>> = openTasks
        }

    internal val settings = MemoryStore()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        driver.close()
    }

    internal suspend fun TestScope.viewModel(): TimerViewModel {
        val viewModel =
            TimerViewModel(timer, activities, presets, taskOptions, settings, ids, clock, SystemZoneProvider)
        viewModel.state.launchIn(backgroundScope)
        viewModel.summary.launchIn(backgroundScope)
        viewModel.await { it.presets.isNotEmpty() }
        return viewModel
    }

    internal suspend fun TimerViewModel.await(condition: (TimerUiState) -> Boolean): TimerUiState =
        state.first { it != null && condition(it) }!!

    internal suspend fun TimerViewModel.started(mode: TimerMode, title: String = "Studio"): TimerUiState {
        this.setup.selectMode(mode)
        this.setup.setTitle(title)
        await { it.setup.mode == mode && it.setup.title == title }
        start()
        return await { it.active != null }
    }

    internal suspend fun entries() =
        activities.observeBetween(clock.current - 2.days, clock.current + 1.days).first()
}
