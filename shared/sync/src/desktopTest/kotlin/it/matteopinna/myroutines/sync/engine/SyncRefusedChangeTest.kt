package it.matteopinna.myroutines.sync.engine

import it.matteopinna.myroutines.database.sync.SyncRow
import it.matteopinna.myroutines.sync.remote.CloudException
import it.matteopinna.myroutines.sync.remote.CloudStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** One change the cloud refuses must not hold back the others. */
class SyncRefusedChangeTest {
    private val inner = FakeCloud()
    private val refused = mutableSetOf<String>()
    private val cloud =
        object : CloudStore by inner {
            override suspend fun push(uid: String, token: String, deviceId: String, schema: Long, rows: List<SyncRow>) {
                if (rows.any { it.id in refused }) throw CloudException.Server(400, "INVALID_ARGUMENT")
                inner.push(uid, token, deviceId, schema, rows)
            }
        }
    private val clock = TestClock()
    private val phone = SyncTestDevice("phone", cloud, clock)

    @Test
    fun theRefusedChangeIsSetAsideAndTheOthersGoThrough() =
        runTest {
            listOf("p1", "p2", "p3").forEach { phone.createProject(it, "Progetto $it") }
            refused += "p2"

            val report = phone.engine.run()

            assertEquals(2, report.uploaded)
            assertNotNull(inner.row("project", "p1"))
            assertNotNull(inner.row("project", "p3"))
            assertNull(inner.row("project", "p2"))
            assertEquals(0, phone.pending())
            assertEquals(1, phone.rows.observeRejectedCount().first())
            assertEquals(1, phone.rows.observeUnsentCount().first())
        }

    @Test
    fun aManualRetryTriesTheSetAsideChangeAgain() =
        runTest {
            phone.createProject("p2", "Progetto")
            phone.createProject("p1", "Altro")
            refused += "p2"
            phone.engine.run()
            refused.clear()

            phone.rows.retryRejected()
            phone.engine.run()

            assertNotNull(inner.row("project", "p2"))
            assertEquals(0, phone.rows.observeRejectedCount().first())
            assertEquals(0, phone.rows.observeUnsentCount().first())
        }

    @Test
    fun aNewerEditOfTheSameRowReplacesTheSetAsideOne() =
        runTest {
            phone.createProject("p2", "Progetto")
            phone.createProject("p1", "Altro")
            refused += "p2"
            phone.engine.run()
            refused.clear()

            clock.millis += 1_000
            phone.renameProject("p2", "Corretto")
            phone.engine.run()

            assertNotNull(inner.row("project", "p2"))
            assertEquals(0, phone.rows.observeRejectedCount().first())
        }

    @Test
    fun whenEverythingIsRefusedNothingIsSetAside() =
        runTest {
            phone.createProject("p1", "Unico")
            refused += "p1"

            assertFailsWith<CloudException.Server> { phone.engine.run() }

            assertEquals(0, phone.rows.observeRejectedCount().first())
            assertEquals(1, phone.pending())
        }
}
