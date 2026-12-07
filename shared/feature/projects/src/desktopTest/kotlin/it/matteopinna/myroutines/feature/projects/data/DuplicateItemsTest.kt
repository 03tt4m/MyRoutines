package it.matteopinna.myroutines.feature.projects.data

import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DuplicateItemsTest : TemplatesAndFieldsFixture() {
    @Test
    fun duplicatedTaskKeepsTheGapsBetweenItsDates() =
        runTest {
            val source =
                ok(tasks.create(TaskDetails(title = "Report", plannedDate = day(-10), dueDate = day(-7))))
            ok(tasks.setState(source, TaskState.COMPLETED))

            val copy = ok(templates.duplicateTask(source, "Report di marzo", day(30)))

            val created = stored(copy)
            assertEquals("Report di marzo", created.title)
            assertEquals(day(30), created.plannedDate)
            assertEquals(day(33), created.dueDate)
            assertEquals(TaskState.TODO, created.state)
        }

    @Test
    fun taskWithoutDatesIsPlannedOnTheChosenDay() =
        runTest {
            val source = ok(tasks.create(TaskDetails(title = "Pulizie")))

            val created = stored(ok(templates.duplicateTask(source, "Pulizie", day(2))))

            assertEquals(day(2), created.plannedDate)
            assertNull(created.dueDate)
        }

    @Test
    fun duplicatedProjectWithoutStartMovesFromItsEarliestDate() =
        runTest {
            val projectId = ok(projects.save(Project(id = "", name = "Trasloco", dueDate = day(20))))
            ok(tasks.create(TaskDetails(title = "Scatole", projectId = projectId, dueDate = day(5))))

            val copy = ok(templates.duplicateProject(projectId, "Trasloco 2", day(100)))

            val row = database.projectQueries.selectById(copy).executeAsOne()
            assertEquals(day(100).toString(), row.start_date)
            assertEquals(day(115).toString(), row.due_date)
            val task =
                database.taskQueries
                    .selectForProject(copy)
                    .executeAsList()
                    .single()
            assertEquals(day(100).toString(), task.due_date)
        }

    @Test
    fun blankNameIsRefused() =
        runTest {
            val source = ok(tasks.create(TaskDetails(title = "Report")))

            assertEquals("name", validationField(templates.duplicateTask(source, "  ", today)))
        }
}
