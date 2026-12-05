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
import it.matteopinna.myroutines.feature.routines.domain.Variant
import kotlinx.coroutines.Dispatchers
import kotlinx.datetime.TimeZone
import java.util.Properties
import kotlin.test.assertIs
import kotlin.time.Clock
import kotlin.time.Instant

/** Real routine repositories on an in-memory database, with a clock the test can move. */
internal class RoutineViewModelFixture {
    var now: Instant = Instant.fromEpochMilliseconds(1_800_000_000_000)

    val clock =
        object : Clock {
            override fun now(): Instant = this@RoutineViewModelFixture.now
        }

    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
    private val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    private val outbox = DeviceIdentityFactory.outbox(database, ids, clock)
    private val payloads = RoutinePayloads(outbox)

    val routines = SqlRoutineRepository(database, payloads, ids, clock, dispatchers)

    val runs =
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

    /** A routine planned for today with two steps. */
    suspend fun savedRoutine(title: String = "Mattina"): String {
        val template =
            Routine(
                id = "",
                title = title,
                schedule = RoutineSchedule(days = setOf(clock.today(TimeZone.currentSystemDefault()).dayOfWeek)),
                steps =
                    listOf(
                        RoutineStep("new-1", "Doccia", minutes = 10),
                        RoutineStep("new-2", "Vestirsi", minutes = 5),
                    ),
            )
        return assertIs<Outcome.Success<String>>(routines.save(template)).value
    }

    suspend fun startedRun(routineId: String): String =
        assertIs<Outcome.Success<String>>(runs.start(routineId, Variant.STANDARD)).value
}
