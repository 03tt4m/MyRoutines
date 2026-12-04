package it.matteopinna.myroutines.feature.projects.domain

import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectState
import it.matteopinna.myroutines.feature.tasks.domain.TemplateDates
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class ProjectHistoryTest {
    private fun project(id: String, parent: String? = null) = Project(id = id, name = id.uppercase(), parentId = parent)

    @Test
    fun changesListOnlyWhatMoved() {
        val before = Project(id = "p", name = "Tesi", state = ProjectState.ACTIVE, dueDate = LocalDate(2027, 1, 15))
        val after =
            before.copy(
                name = " Tesi magistrale ",
                state = ProjectState.ON_HOLD,
                priority = Priority.HIGH,
                dueDate = null,
                parentId = "u",
            )

        val changes = projectChanges(before, after) { id -> if (id == "u") "Università" else null }

        assertEquals(
            listOf(
                ProjectChange(ProjectEventKind.RENAMED, "Tesi", "Tesi magistrale"),
                ProjectChange(ProjectEventKind.STATE, "ACTIVE", "ON_HOLD"),
                ProjectChange(ProjectEventKind.PRIORITY, "0", "3"),
                ProjectChange(ProjectEventKind.DUE, "2027-01-15", null),
                ProjectChange(ProjectEventKind.PARENT, null, "Università"),
            ),
            changes,
        )
        assertEquals(emptyList(), projectChanges(before, before.copy(notes = "solo note")) { null })
    }

    @Test
    fun historyMergesEventsAndCompletedTasksNewestFirst() {
        val events =
            listOf(
                ProjectHistoryItem(ProjectEventKind.CREATED, Instant.fromEpochMilliseconds(10)),
                ProjectHistoryItem(
                    ProjectEventKind.MILESTONE_REACHED,
                    Instant.fromEpochMilliseconds(30),
                    newValue = "Bozza",
                ),
            )
        val completed = listOf("Capitolo 1" to Instant.fromEpochMilliseconds(20))

        val history = projectHistory(events, completed, limit = 2)

        assertEquals(
            listOf(ProjectEventKind.MILESTONE_REACHED, ProjectEventKind.TASK_COMPLETED),
            history.map { it.kind },
        )
        assertEquals("Capitolo 1", history.last().newValue)
    }

    @Test
    fun nestedListPutsChildrenUnderTheirParent() {
        val list =
            listOf(project("b", parent = "a"), project("a"), project("c", parent = "b"), project("d", parent = "gone"))

        val tree = nested(list)

        assertEquals(listOf("a" to 0, "b" to 1, "c" to 2, "d" to 0), tree.map { it.project.id to it.depth })
    }

    @Test
    fun aLoopLeftBySyncStillShowsEveryProject() {
        val loop = listOf(project("a", parent = "b"), project("b", parent = "a"))

        assertEquals(setOf("a", "b"), nested(loop).map { it.project.id }.toSet())
    }

    @Test
    fun aProjectCannotMoveInsideItself() {
        val list = listOf(project("a"), project("b", parent = "a"), project("c", parent = "b"), project("d"))

        assertEquals(setOf("b", "c"), descendantsOf("a", list))
        assertEquals(listOf("d"), parentCandidates("a", list).map { it.id })
        assertEquals(listOf("a", "b", "d"), parentCandidates("c", list).map { it.id })
    }

    @Test
    fun templateDatesCountFromTheAnchorAndNeverGoBack() {
        val anchor = LocalDate(2026, 11, 28)

        assertEquals(3, TemplateDates.offset(LocalDate(2026, 12, 1), anchor))
        assertEquals(0, TemplateDates.offset(LocalDate(2026, 11, 1), anchor), "a past date becomes the anchor")
        assertEquals(null, TemplateDates.offset(null, anchor))
        assertEquals(LocalDate(2027, 1, 7), TemplateDates.dateAt(10, LocalDate(2026, 12, 28)))
    }
}
