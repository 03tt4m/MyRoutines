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
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import java.util.Properties
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** "Proponi il piano ogni mattina" (spec §7): when the offer shows and what answering it does. */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class PlannerMorningProposalFixture {
    internal val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)

    internal val database = MyRoutinesDatabase(driver)

    internal var counter = 0

    internal val ids = IdGenerator { "id-${++counter}" }

    internal val zone = TimeZone.currentSystemDefault()

    internal val day = LocalDate(2026, 11, 2)

    internal val nextDay = day.plus(1, DateTimeUnit.DAY)

    internal var instant: Instant = day.atStartOfDayIn(zone) + 8.hours

    internal val clock =
        object : Clock {
            override fun now(): Instant = instant
        }

    internal val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)

    internal val outbox = DeviceIdentityFactory.outbox(database, ids, clock)

    internal val settings = MorningSettings()

    internal val events =
        SqlEventRepository(
            database,
            outbox,
            ids,
            clock,
            SystemZoneProvider,
            dispatchers,
            ActivityLedger(database, outbox, ids, clock),
        )

    internal val google =
        SqlGoogleEventRepository(database, ids, clock, SystemZoneProvider, dispatchers) {
            "Occupato" to
                "(senza titolo)"
        }

    internal val feed = SqlCalendarFeed(database, dispatchers, google, clock)

    internal val source =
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

    internal fun insertTask() {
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

    internal fun TestScope.planner(): PlannerViewModel {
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
}

internal const val ENABLED = "planner.propose_every_morning"

internal const val ANSWERED_ON = "planner.last_propose_date"
