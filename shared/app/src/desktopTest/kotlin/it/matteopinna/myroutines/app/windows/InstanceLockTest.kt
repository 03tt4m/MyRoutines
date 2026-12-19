package it.matteopinna.myroutines.app.windows

import java.nio.file.Files
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A second start on the same data folder gives up and brings the first one forward (E-A10-1). */
class InstanceLockTest {
    private val folder = Files.createTempDirectory("instance").toFile()
    private val first = InstanceLock(folder)

    @AfterTest
    fun release() {
        first.release()
        folder.deleteRecursively()
    }

    @Test
    fun aSecondStartGivesUpAndShowsTheFirst() {
        val shown = CountDownLatch(1)
        assertTrue(first.acquire { shown.countDown() })

        assertFalse(InstanceLock(folder).acquire {})
        assertTrue(shown.await(5, TimeUnit.SECONDS))
    }

    @Test
    fun theFolderIsFreeAgainOnceTheFirstEnds() {
        assertTrue(first.acquire {})
        first.release()

        val again = InstanceLock(folder)
        assertTrue(again.acquire {})
        again.release()
    }
}
