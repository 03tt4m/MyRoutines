package it.matteopinna.myroutines.sync.engine

import it.matteopinna.myroutines.sync.remote.CloudException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class CloudResetTest {
    private val cloud = FakeCloud()
    private val clock = TestClock()
    private val phone = SyncTestDevice("phone", cloud, clock)
    private val pc = SyncTestDevice("pc", cloud, clock)

    @Test
    fun deletionEmptiesTheCloudAndStopsADeviceThatHadSynced() =
        runTest {
            phone.createProject("p1", "Casa")
            phone.engine.run()
            pc.engine.run()

            phone.engine.deleteCloudData()

            assertNull(cloud.row("project", "p1"))
            assertEquals(emptyMap(), cloud.devices.toMap())
            assertFailsWith<CloudException.WasReset> { pc.engine.run() }
            assertNull(cloud.row("project", "p1"))
            assertEquals("Casa", pc.projectName("p1"))
        }

    @Test
    fun signingInAgainAfterTheWarningSendsTheLocalDataBack() =
        runTest {
            phone.createProject("p1", "Casa")
            phone.engine.run()
            pc.engine.run()
            phone.engine.deleteCloudData()
            assertFailsWith<CloudException.WasReset> { pc.engine.run() }
            pc.rows.forget()

            pc.engine.run()

            assertEquals("p1", cloud.row("project", "p1")?.id)
        }

    @Test
    fun aDeviceThatNeverSyncedJoinsNormally() =
        runTest {
            phone.engine.run()
            phone.engine.deleteCloudData()
            pc.createProject("p2", "Studio")

            pc.engine.run()
            pc.engine.run()

            assertEquals("p2", cloud.row("project", "p2")?.id)
        }
}
