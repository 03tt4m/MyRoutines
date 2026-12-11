package it.matteopinna.myroutines.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import app.cash.turbine.test
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.storage.SharedSettings
import it.matteopinna.myroutines.database.di.createDesktopDriver
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Clock

class SqlKeyValueStoreTest {
    private val database = MyRoutinesDatabase(createDesktopDriver(JdbcSqliteDriver.IN_MEMORY))

    @Test
    fun putThenObserveReturnsLatestValue() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val store = SqlKeyValueStore(database, Clock.System, AppDispatchers(dispatcher, dispatcher, dispatcher))

            store.observe("theme").test {
                assertNull(awaitItem())
                store.put("theme", "DARK")
                assertEquals("DARK", awaitItem())
                store.put("theme", "LIGHT")
                assertEquals("LIGHT", awaitItem())
            }
        }

    @Test
    fun deviceIdIsCreatedOnceAndThenStable() {
        var counter = 0
        val identity = DeviceIdentity(database, IdGenerator { "id-${++counter}" }, Clock.System)
        assertEquals("id-1", identity.deviceId())
        assertEquals("id-1", identity.deviceId())
    }

    @Test
    fun outboxIgnoresDuplicateIdempotencyKeys() {
        repeat(2) {
            database.syncOutboxQueries.enqueue("key-1", "task", "t1", "UPSERT", "{}", 1, "dev", 0, 0)
        }
        assertEquals(1, database.syncOutboxQueries.countPending().executeAsOne())
    }

    @Test
    fun onlySharedKeysAreQueuedForSync() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val outbox = DeviceIdentityFactory.outbox(database, IdGenerator { "device" }, Clock.System)
            val store =
                SqlKeyValueStore(
                    database,
                    Clock.System,
                    AppDispatchers(dispatcher, dispatcher, dispatcher),
                    outbox,
                ) { SharedSettings(setOf("home.start_page")) }

            store.put("home.start_page", "PLANNER")
            store.put("appearance.theme_mode", "DARK")

            assertEquals(1, database.syncOutboxQueries.countPending().executeAsOne())
        }
}
