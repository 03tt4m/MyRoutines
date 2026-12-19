package it.matteopinna.myroutines.sync.tasks

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GoogleTasksProjectListTest : GoogleTasksFixture() {
    @Test
    fun aListOfAProjectGivesItToImportsAndTakesItsTasks() =
        runTest {
            ready()
            project("p")
            use("work", project = "p")
            google.add("work", "dalla lista")
            task("mine", title = "dall'app")
            setProject("mine", "p")

            pass()

            assertTrue(allTasks().all { it.project_id == "p" })
            assertEquals(2, google.live("work").size)
        }

    @Test
    fun aListDeletedOnGoogleIsMadeAgainWithItsTasks() =
        runTest {
            ready()
            project("p")
            use("work", project = "p")
            task("mine", title = "dall'app")
            setProject("mine", "p")
            pass()
            val sent = google.live("work").single()

            // The user deletes the list on Google, and Google its tasks with it (E-A3-4).
            google.lists.remove("work")
            google.edit(sent, "deleted" to true)
            pass()

            val list = store.link("mine")!!.list_id
            assertTrue(list != "work" && list in google.lists)
            assertEquals(1, google.live(list).size)
        }

    @Test
    fun givingATaskAProjectMovesItToThatListOnce() =
        runTest {
            ready()
            project("p")
            google.add("inbox", "da sistemare", id = "g")
            pass()
            val id = allTasks().single().id
            use("work", project = "p")
            setProject(id, "p")

            google.edit("g", "notes" to "cambiata insieme")
            pass()
            pass()

            assertEquals(listOf("g-moved"), google.live("work"))
            assertTrue(google.live("inbox").isEmpty())
            assertEquals("work", store.link(id)!!.list_id)
            assertEquals(1, allTasks().size)
        }

    @Test
    fun aTaskWithSubtasksOnGoogleStaysWhereItIs() =
        runTest {
            ready()
            project("p")
            task("madre")
            task("figlia", parent = "madre")
            pass()
            use("work", project = "p")
            setProject("madre", "p")

            pass()

            assertTrue(google.live("work").isEmpty())
            assertEquals(2, google.live("inbox").size)
        }

    @Test
    fun aMoveGoogleRefusesDoesNotStopThePass() =
        runTest {
            ready()
            project("p")
            task("mine")
            pass()
            use("work", project = "p")
            setProject("mine", "p")
            google.writeFailure = io.ktor.http.HttpStatusCode.BadRequest to "{}"

            pass()

            assertEquals("inbox", store.link("mine")!!.list_id)
        }

    @Test
    fun aProjectWithoutAListGetsOneWithItsNameAndKeepsIt() =
        runTest {
            ready()
            project("p")
            task("mine", title = "dall'app")
            setProject("mine", "p")

            pass()
            pass()

            val created =
                google.lists.entries
                    .single { it.value == "p" }
                    .key
            assertEquals(listOf("dall'app"), google.live(created).map { google.field(it, "title") })
            assertEquals(1, google.calls.count { it == "POST users/@me/lists" })
        }

    @Test
    fun aListThatAlreadyHasTheNameOfTheProjectIsTakenInsteadOfCreatingAnother() =
        runTest {
            ready()
            project("Lavoro")
            task("mine", title = "dall'app")
            setProject("mine", "Lavoro")

            pass()

            assertEquals(listOf("dall'app"), google.live("work").map { google.field(it, "title") })
            assertEquals(0, google.calls.count { it == "POST users/@me/lists" })
        }

    @Test
    fun anOverdueTaskShowsOnItsDeadlineNotOnTheDayItWasPlanned() =
        runTest {
            ready()
            task("late", title = "scaduta", due = "2026-11-10")
            database.taskQueries.setPlannedDate("2026-11-20", clock.millis, "late")

            pass()

            val sent = google.live("inbox").single()
            assertEquals("2026-11-10T00:00:00.000Z", google.field(sent, "due"))
        }
}
