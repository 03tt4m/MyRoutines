package it.matteopinna.myroutines.sync.tasks

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GoogleTasksUploadTest : GoogleTasksFixture() {
    @Test
    fun sendsOnceWhatIsNotOnCalendar() =
        runTest {
            ready()
            task("free", notes = "latte", due = "2026-12-10")
            task("timed", estimate = 30)
            fix("timed", "2026-12-11")
            onCalendar("timed")

            pass()
            pass()

            val sent = google.live("inbox").single()
            assertEquals("free", google.field(sent, "title"))
            assertEquals("latte", google.field(sent, "notes"))
            assertEquals("2026-12-10T00:00:00.000Z", google.field(sent, "due"))
            assertEquals(1, google.calls.count { it.startsWith("POST") })
            assertEquals(0, google.calls.count { it.startsWith("PATCH") })
        }

    @Test
    fun aTaskNotDoneOnItsDayComesBackToTasksWhileItsEventStaysOnCalendar() =
        runTest {
            ready()
            task("late", estimate = 5)
            fix("late", "2026-11-20")
            onCalendar("late")
            task("done", estimate = 5)
            fix("done", "2026-11-20")
            onCalendar("done")
            database.taskQueries.updateState("COMPLETED", clock.millis, clock.millis, "done")

            pass()

            assertEquals(listOf("late"), google.live("inbox").map { google.field(it, "title") })
            assertTrue(
                database.googleCopyQueries
                    .selectCopy("task:late")
                    .executeAsOne()
                    .deleted_at == null,
            )
        }

    @Test
    fun aTaskBackOnTasksAndThenCompletedStaysAmongTheCompletedOfTasks() =
        runTest {
            ready()
            task("late", estimate = 5)
            fix("late", "2026-11-20")
            onCalendar("late")
            pass()
            val sent = google.live("inbox").single()

            database.taskQueries.updateState("COMPLETED", clock.millis, clock.millis, "late")
            pass()

            assertEquals(listOf(sent), google.live("inbox"))
            assertEquals("completed", google.field(sent, "status"))
        }

    @Test
    fun withoutAUsableListNothingLeaves() =
        runTest {
            ready(defaultList = false)
            store.saveBinding(ListBinding("inbox", false))
            use("work")
            task("free")

            pass()

            assertTrue(google.tasks.isEmpty())
        }

    @Test
    fun aTaskWithNoProjectOrCategoryGoesToTheAccountsOwnList() =
        runTest {
            ready(defaultList = false)
            task("free")

            pass()

            assertEquals(1, google.live("inbox").size)
        }

    @Test
    fun anExplicitDeadlineIsSentInsteadOfThePlannedDay() =
        runTest {
            ready()
            task("a", due = "2026-12-20")
            database.taskQueries.setPlannedDate("2026-12-12", clock.millis, "a")

            pass()

            assertEquals("2026-12-20T00:00:00.000Z", google.field(google.live("inbox").single(), "due"))
        }

    @Test
    fun aPlannedTaskWithoutADeadlineReturnsToTasksWithoutADate() =
        runTest {
            ready()
            task("a")
            database.taskQueries.setPlannedDate("2026-11-20", clock.millis, "a")

            pass()

            assertNull(google.field(google.live("inbox").single(), "due"))
        }

    @Test
    fun aFixedTimeWithoutACopyStaysOnTasks() =
        runTest {
            ready()
            task("a")
            fix("a", "2026-12-11")

            pass()

            assertEquals(1, google.live("inbox").size)
        }

    @Test
    fun theCategoryListWinsOverTheDefault() =
        runTest {
            ready()
            database.labelQueries.insertCategory("c1", "Casa", 0, 0, clock.millis, clock.millis)
            use("work", category = "c1")
            task("a", category = "c1")

            pass()

            assertEquals(1, google.live("work").size)
            assertTrue(google.live("inbox").isEmpty())
        }

    @Test
    fun subtasksFollowTheirParentOneLevelDown() =
        runTest {
            ready()
            task("parent")
            task("child", parent = "parent")
            task("grandchild", parent = "child")

            pass()

            val parent = google.tasks.keys.first { google.field(it, "title") == "parent" }
            val child = google.tasks.keys.first { google.field(it, "title") == "child" }
            assertEquals(parent, google.field(child, "parent"))
            assertEquals(2, google.tasks.size)
        }
}
