package it.matteopinna.myroutines.feature.projects.domain

import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectState
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class ProjectOverviewTest {
    private val today = LocalDate(2026, 11, 10)

    private fun task(
        id: String,
        state: TaskState = TaskState.TODO,
        due: LocalDate? = null,
        estimate: Int? = null,
        openStrict: Int = 0,
        asap: Boolean = false,
        priority: Priority = Priority.NONE,
    ) = Task(
        id = id,
        parentId = null,
        title = id,
        notes = "",
        state = state,
        priority = priority,
        asap = asap,
        dueDate = due,
        hardDeadline = false,
        plannedDate = null,
        estimateMinutes = estimate,
        createdAt = Instant.fromEpochMilliseconds(0),
        completedAt = null,
        openStrict = openStrict,
    )

    private fun project(
        start: LocalDate? = null,
        due: LocalDate? = null,
        state: ProjectState = ProjectState.ACTIVE,
    ) = Project(id = "p", name = "Tesi", startDate = start, dueDate = due, state = state)

    @Test
    fun withoutDatesAndOverdueTasksThereIsNoDeadline() {
        val overview = projectOverview(project(), listOf(task("a"), task("b", TaskState.COMPLETED)), today)

        assertEquals(ProjectHealth.NO_DEADLINE, overview.health)
        assertEquals(1, overview.open)
        assertEquals(1, overview.done)
        assertNull(overview.daysToDue)
    }

    @Test
    fun cancelledAndArchivedTasksAreNotCounted() {
        val tasks = listOf(task("a"), task("b", TaskState.CANCELLED), task("c", TaskState.ARCHIVED))

        val overview = projectOverview(project(), tasks, today)

        assertEquals(1, overview.open)
        assertEquals(0, overview.done)
    }

    @Test
    fun allDoneIsDoneEvenAfterTheDeadline() {
        val overview =
            projectOverview(project(due = LocalDate(2026, 11, 1)), listOf(task("a", TaskState.COMPLETED)), today)

        assertEquals(ProjectHealth.DONE, overview.health)
        assertEquals(emptyList(), overview.reasons)
    }

    @Test
    fun closedProjectIsClosed() {
        val overview = projectOverview(project(state = ProjectState.ARCHIVED), listOf(task("a")), today)

        assertEquals(ProjectHealth.CLOSED, overview.health)
    }

    @Test
    fun openTasksAfterTheProjectDeadlineAreLate() {
        val overview = projectOverview(project(due = LocalDate(2026, 11, 9)), listOf(task("a")), today)

        assertEquals(ProjectHealth.LATE, overview.health)
        assertEquals(listOf(HealthReason.PROJECT_PAST_DUE), overview.reasons)
        assertEquals(-1, overview.daysToDue)
    }

    @Test
    fun overdueTasksPutTheProjectAtRisk() {
        val tasks = listOf(task("a", due = LocalDate(2026, 11, 8)), task("b", due = LocalDate(2026, 11, 30)))

        val overview = projectOverview(project(due = LocalDate(2026, 12, 20)), tasks, today)

        assertEquals(ProjectHealth.AT_RISK, overview.health)
        assertEquals(listOf(HealthReason.TASKS_OVERDUE), overview.reasons)
        assertEquals(1, overview.overdue)
    }

    @Test
    fun aTaskDueAfterTheProjectIsAtRisk() {
        val tasks = listOf(task("a", due = LocalDate(2026, 12, 25)))

        val overview = projectOverview(project(due = LocalDate(2026, 12, 20)), tasks, today)

        assertEquals(ProjectHealth.AT_RISK, overview.health)
        assertEquals(listOf(HealthReason.TASK_AFTER_DEADLINE), overview.reasons)
    }

    @Test
    fun doingLessThanTheTimeElapsedIsBehind() {
        // Half of the time has passed (day 9 of 20) and one task out of four is done.
        val tasks = listOf(task("a", TaskState.COMPLETED), task("b"), task("c"), task("d"))
        val project = project(start = LocalDate(2026, 11, 1), due = LocalDate(2026, 11, 21))

        val overview = projectOverview(project, tasks, today)

        assertEquals(ProjectHealth.AT_RISK, overview.health)
        assertEquals(listOf(HealthReason.BEHIND_SCHEDULE), overview.reasons)
    }

    @Test
    fun keepingPaceIsOnTrack() {
        val tasks = listOf(task("a", TaskState.COMPLETED), task("b", TaskState.COMPLETED), task("c"), task("d"))
        val project = project(start = LocalDate(2026, 11, 1), due = LocalDate(2026, 11, 21))

        val overview = projectOverview(project, tasks, today)

        assertEquals(ProjectHealth.ON_TRACK, overview.health)
        assertEquals(emptyList(), overview.reasons)
        assertEquals(11, overview.daysToDue)
    }

    @Test
    fun remainingTimeSumsEstimatesAndCountsTheMissingOnes() {
        val tasks =
            listOf(
                task("a", estimate = 30),
                task("b", estimate = 45),
                task("c"),
                task("d", TaskState.COMPLETED, estimate = 99),
            )

        val overview = projectOverview(project(), tasks, today)

        assertEquals(75, overview.remainingMinutes)
        assertEquals(1, overview.withoutEstimate)
    }

    @Test
    fun nextDeadlinesAreTheThreeSoonestOpenOnes() {
        val tasks =
            listOf(
                task("late", due = LocalDate(2026, 12, 1)),
                task("soon", due = LocalDate(2026, 11, 11)),
                task("undated"),
                task("mid", due = LocalDate(2026, 11, 20)),
                task("done", TaskState.COMPLETED, due = LocalDate(2026, 11, 5)),
                task("far", due = LocalDate(2027, 1, 1)),
            )

        val overview = projectOverview(project(), tasks, today)

        assertEquals(listOf("soon", "mid", "late"), overview.nextDeadlines.map { it.id })
    }

    @Test
    fun nextActionSkipsStalledTasksAndPrefersAsapThenDeadline() {
        val tasks =
            listOf(
                task("blocked", openStrict = 1, asap = true),
                task("waiting", TaskState.WAITING, asap = true),
                task("dated", due = LocalDate(2026, 11, 12)),
                task("urgent", asap = true),
                task("plain"),
            )

        val overview = projectOverview(project(), tasks, today)

        assertEquals("urgent", overview.nextAction?.id)
        assertEquals(2, overview.stalled)
    }
}
