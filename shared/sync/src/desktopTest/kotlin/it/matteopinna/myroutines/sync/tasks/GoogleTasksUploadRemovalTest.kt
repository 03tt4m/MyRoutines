package it.matteopinna.myroutines.sync.tasks

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GoogleTasksUploadRemovalTest : GoogleTasksFixture() {
    @Test
    fun aFixedTimeTakesTheTaskOffGoogleAndLosingItSendsItBack() =
        runTest {
            ready()
            task("parent")
            task("child", parent = "parent")
            pass()

            clock.millis += MINUTE
            setEstimate("parent", 45)
            fix("parent", "2026-12-11")
            onCalendar("parent")
            pass()
            assertTrue(google.live("inbox").isEmpty())
            assertNull(store.link("parent"))

            fix("parent", null)
            onCalendar("parent", copied = false)
            pass()
            assertEquals(2, google.live("inbox").size)
        }

    @Test
    fun deletingHereDeletesThereButAMissingRowDoesNot() =
        runTest {
            ready()
            task("a")
            pass()
            val sent = google.live("inbox").single()

            // The link arrived before its task, as with a late cloud sync.
            store.saveLink("not-here-yet", "inbox", google.add("inbox", "other"), TaskSnapshot("other"))
            database.taskQueries.setDeleted(clock.millis, clock.millis, "a")
            pass()

            assertTrue(google.isDeleted(sent))
            assertEquals(1, google.live("inbox").size)
        }

    @Test
    fun aTaskDeletedForGoodLeavesGoogleToo() =
        runTest {
            ready()
            store.saveLink("gone", "inbox", google.add("inbox", "gone"), TaskSnapshot("gone"))
            database.purgedRowQueries.insert("task/gone", "task", "gone", clock.millis, clock.millis)

            pass()

            assertTrue(google.live("inbox").isEmpty())
        }

    @Test
    fun anotherDeviceOnlyReadsTheLists() =
        runTest {
            use("inbox", isDefault = true)
            task("a")

            val report = pass()

            assertEquals(false, report.active)
            assertEquals(listOf("GET users/@me/lists"), google.calls)
        }
}
