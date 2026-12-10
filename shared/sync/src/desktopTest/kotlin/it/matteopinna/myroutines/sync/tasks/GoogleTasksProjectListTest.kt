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
}
