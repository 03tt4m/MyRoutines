package it.matteopinna.myroutines.sync.engine

import it.matteopinna.myroutines.sync.remote.CloudCursor
import it.matteopinna.myroutines.sync.remote.CloudException
import it.matteopinna.myroutines.sync.remote.CloudPage
import it.matteopinna.myroutines.sync.remote.CloudStore
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull

/** A first download cut short by the quota goes on from the last page next time, not from the start (E-A1-4). */
class SyncStagedDownloadTest {
    private class QuotaAfter(
        private val inner: FakeCloud,
        var pagesLeft: Int,
    ) : CloudStore by inner {
        val starts = mutableListOf<CloudCursor?>()

        override suspend fun pull(uid: String, token: String, after: CloudCursor?, limit: Int): CloudPage {
            if (pagesLeft-- <= 0) throw CloudException.QuotaExceeded()
            starts += after
            return inner.pull(uid, token, after, limit)
        }
    }

    @Test
    fun aFirstDownloadCutShortGoesOnFromTheLastPage() =
        runTest {
            val clock = TestClock()
            val fake = FakeCloud()
            val phone = SyncTestDevice("phone", fake, clock)
            repeat(700) { phone.createProject("p$it", "Progetto $it") }
            phone.engine.run()

            val cloud = QuotaAfter(fake, pagesLeft = 2)
            val pc = SyncTestDevice("pc", cloud, clock)
            assertFailsWith<CloudException.QuotaExceeded> { pc.engine.run() }
            assertEquals(null, pc.projectName("p0"), "nothing is merged before the last page")

            cloud.pagesLeft = 10
            pc.engine.run()

            assertEquals(3, cloud.starts.size, "two pages, then only the third")
            assertNotNull(cloud.starts[2])
            assertEquals("Progetto 0", pc.projectName("p0"))
            assertEquals("Progetto 699", pc.projectName("p699"))
            assertEquals(0, pc.pending(), "the cloud copies are not sent back")
        }
}
