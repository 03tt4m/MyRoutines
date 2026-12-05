package it.matteopinna.myroutines.feature.tasks.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import kotlinx.coroutines.Dispatchers
import kotlinx.datetime.LocalDate
import java.util.Properties
import kotlin.time.Clock

abstract class SqlTaskRepositoryFixture {
    internal val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)

    internal val database = MyRoutinesDatabase(driver)

    internal var counter = 0

    internal val ids = IdGenerator { "id-${++counter}" }

    internal val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)

    internal val outbox = DeviceIdentityFactory.outbox(database, ids, Clock.System)

    internal val tasks =
        SqlTaskRepository(
            database,
            outbox,
            ids,
            Clock.System,
            SystemZoneProvider,
            dispatchers,
            TaskRecurrences(database, outbox, ids, Clock.System, SystemZoneProvider),
            { _, _ -> },
        )

    internal val inbox = SqlInboxRepository(database, outbox, ids, Clock.System, dispatchers)

    internal fun pendingSync() = database.syncOutboxQueries.countPending().executeAsOne()

    internal val schedule =
        TaskDetails(
            title = "Tesi",
            dueDate = LocalDate(2026, 12, 20),
            startDate = LocalDate(2026, 12, 10),
            preferredDate = LocalDate(2026, 12, 12),
            estimateMinMinutes = 30,
            estimateMaxMinutes = 90,
            opportunistic = true,
            difficulty = 4,
        )
}
