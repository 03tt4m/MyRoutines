package it.matteopinna.myroutines.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.id.IdGenerator
import kotlinx.coroutines.Dispatchers
import java.util.Properties
import kotlin.time.Clock
import kotlin.time.Instant

/** An in-memory database with the pieces the repositories of this module need. */
abstract class RepositoryFixture {
    private val driver =
        JdbcSqliteDriver(
            JdbcSqliteDriver.IN_MEMORY,
            Properties().apply { put("foreign_keys", "true") },
            MyRoutinesDatabase.Schema,
        )
    internal val database = MyRoutinesDatabase(driver)
    private var counter = 0
    internal val ids = IdGenerator { "id-${++counter}" }
    internal var millis = 1_800_000_000_000
    internal val clock =
        object : Clock {
            override fun now(): Instant = Instant.fromEpochMilliseconds(millis++)
        }
    internal val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    internal val outbox = DeviceIdentityFactory.outbox(database, ids, clock)

    /** The queued changes of [entity], as the ids of the rows they are about. */
    internal fun queued(entity: String): List<String> =
        database.syncOutboxQueries
            .selectSendable(1_000)
            .executeAsList()
            .filter { it.entity_type == entity }
            .map { it.entity_id }
}
