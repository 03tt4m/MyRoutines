package it.matteopinna.myroutines.feature.goals.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.goals.data.GoalSync
import it.matteopinna.myroutines.feature.goals.data.SqlGoalRepository
import it.matteopinna.myroutines.feature.goals.data.StoreGoalDashboard
import it.matteopinna.myroutines.feature.goals.domain.Goal
import it.matteopinna.myroutines.feature.goals.domain.GoalDashboard
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalPeriod
import it.matteopinna.myroutines.feature.goals.domain.GoalState
import it.matteopinna.myroutines.feature.goals.domain.GoalWidget
import it.matteopinna.myroutines.feature.goals.domain.Levels
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.TimeZone
import java.util.Properties
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class GoalDetailViewModelTest {
    private val clock =
        object : Clock {
            override fun now(): Instant = Instant.fromEpochMilliseconds(1_800_000_000_000)
        }
    private val today = clock.today(TimeZone.currentSystemDefault())
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
    private val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    private val outbox = DeviceIdentityFactory.outbox(database, ids, clock)
    private val repository = SqlGoalRepository(database, GoalSync(database, outbox), ids, clock, dispatchers)
    private val dashboards = StoreGoalDashboard(MemoryStore())

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        driver.close()
    }

    private suspend fun createGoal(): String {
        val goal =
            Goal(
                id = "",
                title = "Leggere",
                kind = GoalKind.QUANTITY,
                unit = "pagine",
                levels = Levels(50.0, 100.0, 150.0),
                startDate = today,
                period = GoalPeriod.NONE,
            )
        return assertIs<Outcome.Success<String>>(repository.create(goal)).value
    }

    private fun TestScope.page(id: String): GoalDetailViewModel {
        val viewModel = GoalDetailViewModel(id, repository, clock, SystemZoneProvider, dashboards)
        listOf(viewModel.status, viewModel.links, viewModel.history, viewModel.dashboard, viewModel.isOverride)
            .forEach { it.launchIn(backgroundScope) }
        return viewModel
    }

    private suspend fun GoalDetailViewModel.loaded() = status.filterNotNull().first()

    @Test
    fun aNewGoalHasNoEntriesMilestonesOrLinks() =
        runTest {
            val viewModel = page(createGoal())

            val data = viewModel.loaded()

            assertEquals("Leggere", data.data.goal.title)
            assertTrue(data.milestones.isEmpty())
            assertTrue(viewModel.links.value.isEmpty())
        }

    @Test
    fun entriesAndMilestonesAppearAndAnEmptyEntryIsRefused() =
        runTest {
            val viewModel = page(createGoal())
            viewModel.loaded()

            assertFalse(viewModel.addEntry(today, null, ""))
            assertFalse(viewModel.addEntry(today, 0.0, ""))
            assertTrue(viewModel.addEntry(today, 30.0, "capitolo 1"))
            viewModel.addMilestone("Metà", 50.0, null)

            val data =
                viewModel.status.filterNotNull().first {
                    it.data.entries.isNotEmpty() &&
                        it.milestones.isNotEmpty()
                }
            assertEquals(
                30.0,
                data.data.entries
                    .single()
                    .amount,
            )
            assertEquals(
                "Metà",
                data.milestones
                    .single()
                    .milestone.title,
            )
        }

    @Test
    fun closingTheGoalIsWrittenInItsHistory() =
        runTest {
            val viewModel = page(createGoal())
            viewModel.loaded()

            viewModel.setState(GoalState.COMPLETED)

            viewModel.status.filterNotNull().first { it.goal.state == GoalState.COMPLETED }
            assertTrue(viewModel.history.first { it.isNotEmpty() }.isNotEmpty())
        }

    @Test
    fun theGoalLayoutCanDifferFromTheSharedOneAndComeBack() =
        runTest {
            val viewModel = page(createGoal())
            viewModel.loaded()
            val custom = GoalDashboard().toggled(GoalWidget.TREND)

            viewModel.setDashboard(custom)
            assertTrue(viewModel.isOverride.first { it })
            assertEquals(custom, viewModel.dashboard.first { it == custom })

            viewModel.resetDashboard()
            assertFalse(viewModel.isOverride.first { !it })
        }

    @Test
    fun deletingTheGoalWhileThePageIsOpenEmptiesIt() =
        runTest {
            val viewModel = page(createGoal())
            viewModel.loaded()
            var closed = false

            viewModel.delete { closed = true }

            viewModel.status.first { it == null }
            assertTrue(closed)
        }

    private class MemoryStore : KeyValueStore {
        private val values = MutableStateFlow(emptyMap<String, String>())

        override fun observe(key: String): Flow<String?> = values.map { it[key] }

        override suspend fun put(key: String, value: String) {
            values.value += key to value
        }
    }
}
