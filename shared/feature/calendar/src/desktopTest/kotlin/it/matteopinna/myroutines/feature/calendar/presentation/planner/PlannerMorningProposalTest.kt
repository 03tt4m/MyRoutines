package it.matteopinna.myroutines.feature.calendar.presentation.planner

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.goals.GoalPush
import it.matteopinna.myroutines.core.goals.GoalSignals
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.routine.RoutinePlanCandidate
import it.matteopinna.myroutines.core.routine.RoutineSignals
import it.matteopinna.myroutines.core.routine.RoutineVariant
import it.matteopinna.myroutines.core.rule.RuleContext
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.database.task.TaskSync
import it.matteopinna.myroutines.feature.calendar.data.SqlCalendarFeed
import it.matteopinna.myroutines.feature.calendar.data.SqlEventRepository
import it.matteopinna.myroutines.feature.calendar.data.SqlGoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.data.SqlPlannerSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import java.util.Properties
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private const val ENABLED = "planner.propose_every_morning"
private const val ANSWERED_ON = "planner.last_propose_date"

/** "Proponi il piano ogni mattina" (spec §7): when the offer shows and what answering it does. */
@OptIn(ExperimentalCoroutinesApi::class)
class PlannerMorningProposalTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
    private val zone = TimeZone.currentSystemDefault()
    private val day = LocalDate(2026, 11, 2)
    private val nextDay = day.plus(1, DateTimeUnit.DAY)
    private var instant: Instant = day.atStartOfDayIn(zone) + 8.hours
    private val clock =
        object : Clock {
            override fun now(): Instant = instant
        }
    private val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    private val outbox = DeviceIdentityFactory.outbox(database, ids, clock)
    private val settings = MorningSettings()
    private val events =
        SqlEventRepository(
            database,
            outbox,
            ids,
            clock,
            SystemZoneProvider,
            dispatchers,
            ActivityLedger(database, outbox, ids, clock),
        )
    private val google =
        SqlGoogleEventRepository(database, ids, clock, SystemZoneProvider, dispatchers) {
            "Occupato" to
                "(senza titolo)"
        }
    private val feed = SqlCalendarFeed(database, dispatchers, google, clock)
    private val source =
        SqlPlannerSource(
            database,
            settings,
            dispatchers,
            TaskSync(database, outbox, clock),
            object : it.matteopinna.myroutines.core.task.DependencyBlocker {
                override fun observeBlocked() = flowOf(emptySet<String>())
            },
        )

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun insertTask() {
        val now = clock.now().toEpochMilliseconds()
        database.taskQueries.insert(
            "t1",
            null,
            "t1",
            "",
            "TODO",
            0,
            0,
            day.toString(),
            0,
            null,
            30,
            0,
            null,
            now,
            now,
            null,
            null,
            "TARGET",
            null,
            null,
        )
    }

    private fun TestScope.planner(): PlannerViewModel {
        val routines =
            object : RoutineSignals {
                override fun observePlannedOn(day: LocalDate, context: RuleContext): Flow<List<RoutinePlanCandidate>> =
                    flowOf(emptyList())

                override suspend fun start(routineId: String, variant: RoutineVariant): Outcome<String> =
                    Outcome.Success("run")
            }
        val goals =
            object : GoalSignals {
                override fun observeTaskPushes(): Flow<Map<String, GoalPush>> = flowOf(emptyMap())

                override fun observeGoalsNeedingTime(): Flow<List<GoalPush>> = flowOf(emptyList())
            }
        val viewModel = PlannerViewModel(events, feed, google, source, clock, SystemZoneProvider, goals, routines)
        backgroundScope.launch { viewModel.state.collect {} }
        backgroundScope.launch { viewModel.shouldProposeMorningPlan.collect {} }
        return viewModel
    }

    @Test
    fun switchedOffNeverProposes() =
        runTest {
            insertTask()
            val viewModel = planner()
            viewModel.state.filterNotNull().first { it.plan.blocks.isNotEmpty() }
            runCurrent()
            assertFalse(viewModel.shouldProposeMorningPlan.value)
        }

    @Test
    fun nothingToPlanDoesNotPropose() =
        runTest {
            settings.put(ENABLED, "true")
            val viewModel = planner()
            viewModel.state.filterNotNull().first()
            runCurrent()
            assertFalse(viewModel.shouldProposeMorningPlan.value)
        }

    @Test
    fun anAnswerFromYesterdayOrAnUnreadableOneProposesAgain() =
        runTest {
            insertTask()
            settings.put(ENABLED, "true")
            settings.put(ANSWERED_ON, "2026-11-01")
            val viewModel = planner()
            viewModel.shouldProposeMorningPlan.first { it }
            settings.put(ANSWERED_ON, day.toString())
            viewModel.shouldProposeMorningPlan.first { !it }
            settings.put(ANSWERED_ON, "non una data")
            viewModel.shouldProposeMorningPlan.first { it }
        }

    @Test
    fun notNowHidesItWithoutWritingAnything() =
        runTest {
            insertTask()
            settings.put(ENABLED, "true")
            val viewModel = planner()
            viewModel.shouldProposeMorningPlan.first { it }

            viewModel.dismissMorningProposal()

            viewModel.shouldProposeMorningPlan.first { !it }
            assertEquals(day, source.observeLastProposeDate().first())
            assertEquals(emptyList(), events.observeBetween(day, day).first())
        }

    @Test
    fun applyingWritesTheBlocksAndAnswersForToday() =
        runTest {
            insertTask()
            settings.put(ENABLED, "true")
            val viewModel = planner()
            viewModel.shouldProposeMorningPlan.first { it }
            assertNull(source.observeLastProposeDate().first())

            viewModel.applyMorningProposal()

            viewModel.shouldProposeMorningPlan.first { !it }
            assertEquals(day, source.observeLastProposeDate().first())
            assertEquals(listOf("t1"), events.observeBetween(day, day).first().map { it.taskId })
        }

    @Test
    fun afterMidnightTheOfferReturnsOnTheNewDay() =
        runTest {
            insertTask()
            settings.put(ENABLED, "true")
            val viewModel = planner()
            viewModel.shouldProposeMorningPlan.first { it }
            viewModel.dismissMorningProposal()
            viewModel.shouldProposeMorningPlan.first { !it }

            instant = nextDay.atStartOfDayIn(zone) + 5.minutes
            advanceTimeBy(10.minutes)
            runCurrent()
            // The screen still shows yesterday: no offer for a past day.
            assertFalse(viewModel.shouldProposeMorningPlan.value)

            viewModel.goToday()
            viewModel.shouldProposeMorningPlan.first { it }
        }
}

private class MorningSettings : KeyValueStore {
    private val data = MutableStateFlow<Map<String, String>>(emptyMap())

    override fun observe(key: String): Flow<String?> = data.map { it[key] }

    override suspend fun put(key: String, value: String) {
        data.value = data.value + (key to value)
    }
}
