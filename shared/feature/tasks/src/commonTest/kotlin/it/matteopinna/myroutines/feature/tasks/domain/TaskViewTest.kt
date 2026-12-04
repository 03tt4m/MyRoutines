package it.matteopinna.myroutines.feature.tasks.domain

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class TaskViewTest {
    private fun task(
        id: String,
        state: TaskState = TaskState.TODO,
        openStrict: Int = 0,
        openRecommended: Int = 0,
    ) = Task(
        id = id,
        parentId = null,
        title = id,
        notes = "",
        state = state,
        priority = Priority.NONE,
        asap = false,
        dueDate = null,
        hardDeadline = false,
        plannedDate = null,
        estimateMinutes = null,
        createdAt = Instant.fromEpochMilliseconds(0),
        completedAt = null,
        openStrict = openStrict,
        openRecommended = openRecommended,
    )

    private val tasks =
        listOf(
            task("todo"),
            task("in-progress", state = TaskState.IN_PROGRESS),
            task("recommended-only", openRecommended = 1),
            task("waiting", state = TaskState.WAITING),
            task("delegated", state = TaskState.DELEGATED),
            task("marked-blocked", state = TaskState.BLOCKED),
            task("needs-prerequisite", openStrict = 2),
            task("suspended", state = TaskState.SUSPENDED),
            task("done", state = TaskState.COMPLETED),
            // A completed task never counts as blocked, even if a prerequisite reopened.
            task("done-with-prerequisite", state = TaskState.COMPLETED, openStrict = 1),
        )

    private fun shown(view: TaskView) = tasks.filter(view::includes).map { it.id }

    @Test
    fun allShowsEverything() {
        assertEquals(tasks.map { it.id }, shown(TaskView.ALL))
    }

    @Test
    fun readyKeepsOnlyWhatCanBeDoneNow() {
        assertEquals(listOf("todo", "in-progress", "recommended-only"), shown(TaskView.READY))
    }

    @Test
    fun waitingIncludesDelegatedWork() {
        assertEquals(listOf("waiting", "delegated"), shown(TaskView.WAITING))
    }

    @Test
    fun blockedIncludesOpenStrictPrerequisites() {
        assertEquals(listOf("marked-blocked", "needs-prerequisite"), shown(TaskView.BLOCKED))
    }

    @Test
    fun scheduleFiltersCombineAndDropWhatNoTaskHas() {
        val today = LocalDate(2026, 12, 5)
        val list =
            listOf(
                task("extra").copy(opportunistic = true, difficulty = 2),
                task("later").copy(startDate = LocalDate(2026, 12, 6)),
                task("starts-today").copy(startDate = today),
                task("done", state = TaskState.COMPLETED).copy(startDate = LocalDate(2026, 12, 6)),
            )
        val ids = { filter: ScheduleFilter -> list.filter { filter.includes(it, today) }.map { it.id } }

        assertEquals(list.map { it.id }, ids(ScheduleFilter()))
        assertEquals(listOf("later"), ids(ScheduleFilter(notStartedOnly = true)))
        assertEquals(listOf("extra"), ids(ScheduleFilter(opportunisticOnly = true, difficulty = 2)))
        assertEquals(emptyList(), ids(ScheduleFilter(opportunisticOnly = true, notStartedOnly = true)))
        assertEquals(ScheduleFilter(), ScheduleFilter(true, true, 5).validFor(emptyList(), today))
        assertEquals(ScheduleFilter(true, true), ScheduleFilter(true, true, 5).validFor(list, today))
    }
}
