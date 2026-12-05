package it.matteopinna.myroutines.feature.routines.data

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
import it.matteopinna.myroutines.feature.routines.domain.Requirement
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineStep
import it.matteopinna.myroutines.feature.routines.domain.Variant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
import java.util.Properties
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

abstract class SqlRoutineRepositoriesFixture {
    internal val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)

    internal val database = MyRoutinesDatabase(driver)

    internal var counter = 0

    internal val ids = IdGenerator { "id-${++counter}" }

    internal val clock = FakeClock(Instant.fromEpochMilliseconds(1_800_000_000_000))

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

    internal val template =
        Routine(
            id = "",
            title = "Mattina",
            schedule = RoutineSchedule(days = setOf(clock.today(TimeZone.currentSystemDefault()).dayOfWeek)),
            steps =
                listOf(
                    RoutineStep("new-1", "Bagno", isPhase = true),
                    RoutineStep("new-2", "Doccia", minutes = 10),
                    RoutineStep(
                        "new-3",
                        "Skincare",
                        requirement = Requirement.OPTIONAL,
                        variants = setOf(Variant.FULL),
                    ),
                    RoutineStep("new-4", "Vestirsi", minutes = 5),
                ),
        )

    internal suspend fun saved(): Routine {
        val id = assertIs<Outcome.Success<String>>(routines.save(template)).value
        return routines.observe(id).first()!!
    }

    internal suspend fun started(routine: Routine, variant: Variant = Variant.STANDARD): String =
        assertIs<Outcome.Success<String>>(runs.start(routine.id, variant)).value
}
