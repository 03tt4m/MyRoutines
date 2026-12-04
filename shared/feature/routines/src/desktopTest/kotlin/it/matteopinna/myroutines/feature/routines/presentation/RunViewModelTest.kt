package it.matteopinna.myroutines.feature.routines.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.routine.RoutineSchedule
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.feature.routines.data.RoutinePayloads
import it.matteopinna.myroutines.feature.routines.data.SqlRoutineRepository
import it.matteopinna.myroutines.feature.routines.data.SqlRunRepository
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineStep
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.StepState
import it.matteopinna.myroutines.feature.routines.domain.Variant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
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
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class RunViewModelTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
    private val clock =
        object : Clock {
            override fun now(): Instant = Instant.fromEpochMilliseconds(1_800_000_000_000)
        }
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

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private suspend fun startedRun(): String {
        val template =
            Routine(
                id = "",
                title = "Mattina",
                schedule = RoutineSchedule(days = setOf(clock.today(TimeZone.currentSystemDefault()).dayOfWeek)),
                steps =
                    listOf(
                        RoutineStep("new-1", "Doccia", minutes = 10),
                        RoutineStep("new-2", "Vestirsi", minutes = 5),
                    ),
            )
        val routineId = assertIs<Outcome.Success<String>>(routines.save(template)).value
        return assertIs<Outcome.Success<String>>(runs.start(routineId, Variant.STANDARD)).value
    }

    @Test
    fun aTapMarksTheStepDoneAndASecondTapUndoesIt() =
        runTest {
            val viewModel = RunViewModel(startedRun(), runs, routines, clock)
            viewModel.state.launchIn(backgroundScope)
            val first = assertNotNull(viewModel.state.first { it != null }).run.steps.first { !it.isPhase }

            viewModel.toggle(first)
            val done =
                viewModel.state.first { s ->
                    s?.run?.steps?.any { it.id == first.id && it.state == StepState.DONE } ==
                        true
                }
            assertNotNull(done)

            viewModel.toggle(done.run.steps.first { it.id == first.id })
            viewModel.state.first { s ->
                s?.run?.steps?.any { it.id == first.id && it.state == StepState.PENDING } ==
                    true
            }
        }

    @Test
    fun addedStepsShowUpAndFinishingReportsTheFinalState() =
        runTest {
            val viewModel = RunViewModel(startedRun(), runs, routines, clock)
            viewModel.state.launchIn(backgroundScope)
            viewModel.addStep("Caffè")
            val withCoffee = viewModel.state.first { s -> s?.run?.steps?.any { it.title == "Caffè" } == true }
            assertNotNull(withCoffee)

            var finished: RunState? = null
            viewModel.finish("") { finished = it }.join()
            assertNotNull(finished)
            assertEquals(false, finished!!.isActive)
        }
}
