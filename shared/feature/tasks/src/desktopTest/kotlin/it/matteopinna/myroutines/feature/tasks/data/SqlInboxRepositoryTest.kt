package it.matteopinna.myroutines.feature.tasks.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.inbox.ConversionType
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.tasks.domain.InboxItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock

class SqlInboxRepositoryTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
    private val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    private val outbox = DeviceIdentityFactory.outbox(database, ids, Clock.System)
    private val inbox = SqlInboxRepository(database, outbox, ids, Clock.System, dispatchers)

    private suspend fun capture() = assertIs<Outcome.Success<InboxItem>>(inbox.capture("Tesi")).value.id

    private fun row(id: String) = database.inboxItemQueries.selectById(id).executeAsOne()

    private fun pendingSync() = database.syncOutboxQueries.countPending().executeAsOne()

    @Test
    fun markConvertedClosesTheCaptureAndQueuesIt() =
        runTest {
            val id = capture()
            val queued = pendingSync()

            assertIs<Outcome.Success<Unit>>(inbox.markConverted(id, ConversionType.PROJECT, "p1"))

            assertTrue(inbox.observeOpen().first().isEmpty())
            assertEquals("PROJECT", row(id).converted_type)
            assertEquals("p1", row(id).converted_id)
            assertEquals("Tesi", row(id).raw_text)
            assertNotNull(row(id).processed_at)
            assertTrue(pendingSync() >= queued)
            assertEquals(2, row(id).version)
        }

    @Test
    fun aSecondMarkChangesNothing() =
        runTest {
            val id = capture()
            inbox.markConverted(id, ConversionType.EVENT, "first")
            val before = row(id)
            val queued = pendingSync()

            assertIs<Outcome.Success<Unit>>(inbox.markConverted(id, ConversionType.GOAL, "second"))

            assertEquals(before, row(id))
            assertEquals(queued, pendingSync())
        }

    @Test
    fun anUnknownCaptureIsIgnored() =
        runTest {
            assertIs<Outcome.Success<Unit>>(inbox.markConverted("missing", ConversionType.GOAL, "g"))
            assertEquals(0, pendingSync())
        }

    @Test
    fun reopenBringsTheCaptureBackAndItCanBeConvertedAgain() =
        runTest {
            val id = capture()
            inbox.markConverted(id, ConversionType.ROUTINE, "r1")

            inbox.reopen(id)

            assertEquals(
                id,
                inbox
                    .observeOpen()
                    .first()
                    .single()
                    .id,
            )
            assertNull(row(id).converted_type)
            assertNull(row(id).converted_id)
            inbox.markConverted(id, ConversionType.GOAL, "g1")
            assertEquals("g1", row(id).converted_id)
        }
}
