package it.matteopinna.myroutines.sync.engine

import it.matteopinna.myroutines.database.sync.SyncRow
import it.matteopinna.myroutines.sync.remote.CloudCursor
import it.matteopinna.myroutines.sync.remote.CloudException
import it.matteopinna.myroutines.sync.remote.CloudPage
import it.matteopinna.myroutines.sync.remote.CloudStore
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/** A failing cloud must be retried with growing waits, not on every write to the queue (ADR 0007, E-A1-1). */
class SyncCoordinatorBackoffTest {
    private class FailingPushes(
        private val inner: FakeCloud,
        private val error: CloudException,
    ) : CloudStore by inner {
        var pulls = 0

        override suspend fun push(uid: String, token: String, deviceId: String, schema: Long, rows: List<SyncRow>) =
            throw error

        override suspend fun pull(uid: String, token: String, after: CloudCursor?, limit: Int): CloudPage {
            pulls++
            return inner.pull(uid, token, after, limit)
        }
    }

    private fun TestScope.started(cloud: CloudStore): SyncCoordinator {
        val device = SyncTestDevice("phone", cloud, TestClock())
        device.createProject("p1", "Tesi")
        return testCoordinator(device, cloud, backgroundScope).also { it.start() }
    }

    @Test
    fun aServerOutageIsRetriedWithGrowingWaits() =
        runTest {
            val cloud = FailingPushes(FakeCloud(), CloudException.Server(503, "unavailable"))
            started(cloud)

            advanceTimeBy(5.minutes)
            runCurrent()

            // A first pass, then retries after 1, 2 and 4 minutes at most.
            assertTrue(cloud.pulls in 1..4, "passes in 5 minutes: ${cloud.pulls}")
        }

    @Test
    fun aChangeEveryEntryOfWhichIsRefusedDoesNotLoop() =
        runTest {
            val cloud = FailingPushes(FakeCloud(), CloudException.Server(400, "invalid"))
            started(cloud)

            advanceTimeBy(5.minutes)
            runCurrent()

            assertTrue(cloud.pulls in 1..4, "passes in 5 minutes: ${cloud.pulls}")
        }

    @Test
    fun sincronizzaOraStillRunsDuringTheWait() =
        runTest {
            val cloud = FailingPushes(FakeCloud(), CloudException.Server(503, "unavailable"))
            val coordinator = started(cloud)
            runCurrent()
            val before = cloud.pulls

            coordinator.request(manual = true)
            runCurrent()

            assertEquals(before + 1, cloud.pulls)
        }
}
