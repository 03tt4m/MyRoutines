package it.matteopinna.myroutines.sync.tasks

import io.ktor.http.HttpStatusCode
import it.matteopinna.myroutines.sync.remote.CloudException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class GoogleTasksMergeTest : GoogleTasksFixture() {
    private suspend fun sent(id: String = "a", notes: String = ""): String {
        ready()
        task(id, notes = notes)
        pass()
        return google.live("inbox").single()
    }

    @Test
    fun changesOfDifferentFieldsMeet() =
        runTest {
            val remote = sent()
            clock.millis += MINUTE
            google.edit(remote, "title" to "da Google", "due" to "2026-12-24T00:00:00.000Z")
            edit("a", notes = "dall'app")

            val report = pass()

            assertEquals("da Google", row("a").title)
            assertEquals("2026-12-24", row("a").due_date)
            assertEquals("dall'app", google.field(remote, "notes"))
            assertEquals(0, report.conflicts)
        }

    @Test
    fun theNewerChangeWinsAndTheOtherIsKept() =
        runTest {
            val remote = sent()
            clock.millis += MINUTE
            google.edit(remote, "title" to "vecchio")
            edit("a", title = "nuovo")

            val report = pass()

            assertEquals("nuovo", google.field(remote, "title"))
            assertEquals(1, report.conflicts)
            val lost = decodeLost(store.link("a")!!.conflict!!)!!
            assertEquals("vecchio", lost.values.title)
            assertEquals(false, lost.fromApp)
        }

    @Test
    fun completionCrossesBothWays() =
        runTest {
            val remote = sent()
            clock.millis += MINUTE
            google.edit(remote, "status" to "completed")
            pass()
            assertEquals("COMPLETED", row("a").state)

            clock.millis += MINUTE
            database.taskQueries.updateState("TODO", null, clock.millis, "a")
            pass()
            assertEquals("needsAction", google.field(remote, "status"))
        }

    @Test
    fun textCutForGoogleStaysWholeHere() =
        runTest {
            val long = "x".repeat(NOTES_LIMIT + 10)
            val remote = sent(notes = long)
            clock.millis += MINUTE
            google.edit(remote, "title" to "nuovo titolo")

            pass()

            assertEquals(long, row("a").notes)
            assertEquals("nuovo titolo", row("a").title)
        }

    @Test
    fun anEmptyTitleOnGoogleDoesNotEraseOurs() =
        runTest {
            val remote = sent()
            clock.millis += MINUTE
            google.edit(remote, "title" to "")

            pass()

            assertEquals("a", row("a").title)
        }

    @Test
    fun deletedOnGoogleGoesToTheTrash() =
        runTest {
            val remote = sent()
            clock.millis += MINUTE
            google.edit(remote, "deleted" to true)

            pass()
            pass()

            assertNotNull(row("a").deleted_at)
            assertNull(store.link("a"))
            assertEquals(1, google.tasks.size)
        }

    @Test
    fun aPatchOnAMissingTaskUnlinksAndTheNextPassSendsItAgain() =
        runTest {
            val remote = sent()
            google.tasks.remove(remote)
            edit("a", title = "b")

            pass()
            assertEquals("b", google.field(google.live("inbox").single(), "title"))
        }

    @Test
    fun aRateLimitStopsThePassAndNothingIsLost() =
        runTest {
            ready()
            task("a")
            google.writeFailure = HttpStatusCode.Forbidden to """{"error":{"message":"rateLimitExceeded"}}"""

            assertFailsWith<CloudException.QuotaExceeded> { pass() }
            assertNull(
                database.googleTasksQueries
                    .selectList("inbox")
                    .executeAsOne()
                    .updated_min,
            )

            google.writeFailure = null
            pass()
            assertEquals(1, google.live("inbox").size)
        }

    @Test
    fun anUnreadableAnswerIsAnError() =
        runTest {
            ready()
            google.failure = HttpStatusCode.OK to "<html>"

            assertFailsWith<Exception> { pass() }
        }
}
