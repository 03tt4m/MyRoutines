package it.matteopinna.myroutines.feature.routines.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.rule.RuleContext
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import kotlinx.coroutines.Dispatchers
import kotlinx.datetime.LocalTime
import java.util.Properties
import kotlin.time.Instant

abstract class PlannerRoutineSignalsFixture {
    internal val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)

    internal val database = MyRoutinesDatabase(driver)

    internal var counter = 0

    internal val ids = IdGenerator { "id-${++counter}" }

    internal val clock = SignalsFakeClock(Instant.fromEpochMilliseconds(1_800_000_000_000))

    internal val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)

    internal val outbox = DeviceIdentityFactory.outbox(database, ids, clock)

    internal val payloads = RoutinePayloads(outbox)

    internal val routines = SqlRoutineRepository(database, payloads, ids, clock, dispatchers)

    internal val runs =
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

    internal val signals = PlannerRoutineSignals(routines, runs, clock, SystemZoneProvider)

    internal val context = RuleContext(now = LocalTime(12, 0))
}
