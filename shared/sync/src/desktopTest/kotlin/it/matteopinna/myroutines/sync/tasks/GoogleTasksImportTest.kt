package it.matteopinna.myroutines.sync.tasks

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class GoogleTasksImportTest : GoogleTasksFixture() {
    private fun waiting() = database.googleTasksQueries.selectWaiting().executeAsList()

    @Test
    fun unknownTasksWaitToBeAccepted() =
        runTest {
            ready()
            settings.setConfirmImports(true)
            database.labelQueries.insertCategory("c1", "Casa", 0, 0, clock.millis, clock.millis)
            use("inbox", category = "c1", isDefault = true)
            val id = google.add("inbox", "comprare il pane", extra = mapOf("due" to "2026-12-11T00:00:00.000Z"))
            google.add("inbox", "fatta", extra = mapOf("status" to "completed"))
            google.add("inbox", "")

            pass()
            assertTrue(allTasks().isEmpty())
            assertEquals(listOf(id), waiting().map { it.id })

            imports.create(id, priority = 2)
            pass()

            val task = allTasks().single()
            assertEquals("comprare il pane", task.title)
            assertEquals("2026-12-11", task.due_date)
            assertEquals("c1", task.category_id)
            assertEquals(3, google.tasks.size)
            assertTrue(waiting().isEmpty())
        }

    @Test
    fun aDismissedTaskStaysAwayAlsoAfterAChange() =
        runTest {
            ready()
            settings.setConfirmImports(true)
            val id = google.add("inbox", "no")
            pass()

            imports.dismiss(id)
            clock.millis += MINUTE
            google.edit(id, "title" to "ancora no")
            pass()

            assertTrue(waiting().isEmpty())
            assertTrue(allTasks().isEmpty())
        }

    @Test
    fun withoutConfirmationSubtasksArriveUnderTheirParent() =
        runTest {
            ready()
            google.add("inbox", "figlia", id = "child", extra = mapOf("parent" to "root"))
            google.add("inbox", "madre", id = "root")
            google.pageSize = 1

            pass()
            pass()

            val parent = allTasks().single()
            val child =
                database.taskQueries
                    .selectChildren(parent.id)
                    .executeAsList()
                    .single()
            assertEquals("figlia", child.title)
            assertEquals(2, google.tasks.size)
        }

    @Test
    fun theSameTaskOnBothSidesIsLinkedAndNotDoubled() =
        runTest {
            ready()
            // Same title and same deadline: without a deadline the title alone does not make a twin (ADR 0059).
            task("a", title = "uguale", due = "2026-12-11")
            val id = google.add("inbox", "uguale", extra = mapOf("due" to "2026-12-11T00:00:00.000Z"))

            pass()

            assertEquals(id, assertNotNull(store.link("a")).google_id)
            assertEquals(1, google.tasks.size)
            assertEquals(1, allTasks().size)
        }

    @Test
    fun aSubtaskElsewhereIsNotTakenForTheSameTask() =
        runTest {
            ready()
            settings.setConfirmImports(true)
            task("parent", estimate = 30)
            task("a", title = "uguale", parent = "parent")
            val id = google.add("inbox", "uguale")

            pass()
            pass()

            assertEquals(listOf(id), waiting().map { it.id })
            assertTrue(!google.isDeleted(id))
        }

    @Test
    fun aGoogleTaskLikeASubtaskWithTheSameDayIsNotLinkedNorDeleted() =
        runTest {
            ready()
            settings.setConfirmImports(true)
            task("parent", estimate = 30)
            task("a", title = "Comprare latte", due = "2026-12-11", parent = "parent")
            val id = google.add("inbox", "Comprare latte", extra = mapOf("due" to "2026-12-11T00:00:00.000Z"))

            pass()
            pass()

            // Same title and day, but a top-level task on Google: not the subtask's twin (E-A3-2).
            assertTrue(!google.isDeleted(id))
            assertTrue(store.link("a")?.google_id != id)
        }

    @Test
    fun everyListIsUsedAndItsTasksEnterAtOnceWithTheirDay() =
        runTest {
            settings.claim()
            google.add("inbox", "comprare il pane", extra = mapOf("due" to "2026-12-11T00:00:00.000Z"))
            google.add("work", "chiamare Anna")

            pass()

            val tasks = allTasks().associateBy { it.title }
            assertEquals(setOf("comprare il pane", "chiamare Anna"), tasks.keys)
            assertEquals("2026-12-11", tasks.getValue("comprare il pane").due_date)
            assertTrue(tasks.values.all { it.size == "NORMAL" && it.needs_review == 1L })
            assertTrue(waiting().isEmpty())
        }

    @Test
    fun aListSwitchedOffStaysOffAndANewOneIsUsed() =
        runTest {
            ready()
            store.saveBinding(ListBinding("work", false, null, null, false))
            google.add("work", "ignorata")
            pass()

            google.lists["home"] = "Casa"
            google.add("home", "annaffiare")
            pass()

            assertEquals(listOf("annaffiare"), allTasks().map { it.title })
        }

    @Test
    fun takingTheRoleAndLeavingIt() =
        runTest {
            settings.claimIfFree()
            assertTrue(settings.isActive())
            assertEquals("Telefono", settings.deviceName())

            settings.release()
            assertEquals(null, settings.otherDevice.first())
        }
}
