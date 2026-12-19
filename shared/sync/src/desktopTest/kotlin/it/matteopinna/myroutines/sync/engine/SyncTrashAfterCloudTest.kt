package it.matteopinna.myroutines.sync.engine

import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The Trash retention acts on data as the cloud has it, never on what a device left behind remembers (E-A1-2). */
class SyncTrashAfterCloudTest {
    private val day = 24L * 60 * 60 * 1000
    private val clock = TestClock()
    private val cloud = FakeCloud()
    private val phone = SyncTestDevice("phone", cloud, clock)
    private val pc = SyncTestDevice("pc", cloud, clock)

    @Test
    fun aDeviceLeftBehindDoesNotPurgeWhatAnotherOneRestored() =
        runTest {
            phone.createProject("p1", "Tesi")
            phone.engine.run()
            pc.engine.run()
            pc.deleteProject("p1")
            pc.engine.run()

            clock.millis += 20 * day
            phone.engine.run()
            phone.database.projectQueries.setDeleted(null, clock.millis, "p1")
            phone.renameProject("p1", "Tesi ripristinata")
            phone.engine.run()

            clock.millis += 11 * day
            val coordinator = testCoordinator(pc, cloud, backgroundScope)
            var purged = false
            backgroundScope.launch {
                coordinator.awaitCloudChecked()
                pc.trash.purgeExpired()
                purged = true
            }
            runCurrent()
            assertFalse(purged, "the purge waits for a pass")

            coordinator.syncOnce()
            runCurrent()
            assertTrue(purged)
            pc.engine.run()
            phone.engine.run()

            assertEquals("Tesi ripristinata", phone.projectName("p1"))
            assertEquals("Tesi ripristinata", pc.projectName("p1"))
        }

    @Test
    fun withoutCloudOrAccountTheTrashIsCleanedAtOnce() =
        runTest {
            assertTrue(testCoordinator(pc, cloud, backgroundScope, configured = false).status.value.cloudChecked)
            assertTrue(testCoordinator(pc, cloud, backgroundScope, signedIn = false).status.value.cloudChecked)
            assertFalse(testCoordinator(pc, cloud, backgroundScope).status.value.cloudChecked)
        }
}
