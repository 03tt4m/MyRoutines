package it.matteopinna.myroutines.feature.tasks.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class TaskSectionsTest {
    private val today = LocalDate(2026, 11, 26)

    private fun task(
        id: String,
        due: LocalDate? = null,
        planned: LocalDate? = null,
        asap: Boolean = false,
        priority: Priority = Priority.NONE,
        state: TaskState = TaskState.TODO,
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
        plannedDate = planned,
        estimateMinutes = null,
        createdAt = Instant.fromEpochMilliseconds(id.hashCode().toLong()),
        completedAt = null,
    )

    @Test
    fun assignsEachTaskToOneSection() {
        val sections =
            groupTasks(
                listOf(
                    task("late", due = LocalDate(2026, 11, 20)),
                    task("due-today", due = today),
                    task("planned-today", planned = today),
                    task("asap", asap = true),
                    task("later", due = LocalDate(2026, 12, 3)),
                    task("someday"),
                    task("done", state = TaskState.COMPLETED, due = LocalDate(2026, 11, 1)),
                ),
                today,
            )
        assertEquals(listOf("late"), sections.getValue(TaskSection.OVERDUE).map { it.id })
        assertEquals(setOf("due-today", "planned-today"), sections.getValue(TaskSection.TODAY).map { it.id }.toSet())
        assertEquals(listOf("asap"), sections.getValue(TaskSection.ASAP).map { it.id })
        assertEquals(listOf("later"), sections.getValue(TaskSection.UPCOMING).map { it.id })
        assertEquals(listOf("someday"), sections.getValue(TaskSection.NO_DATE).map { it.id })
        assertEquals(listOf("done"), sections.getValue(TaskSection.COMPLETED).map { it.id })
    }

    @Test
    fun overdueWinsOverAsap() {
        val late = task("late-asap", due = LocalDate(2026, 11, 1), asap = true)
        assertEquals(TaskSection.OVERDUE, sectionOf(late, today))
    }

    @Test
    fun sectionsComeInDisplayOrder() {
        val sections = groupTasks(listOf(task("someday"), task("late", due = LocalDate(2026, 1, 1))), today)
        assertEquals(listOf(TaskSection.OVERDUE, TaskSection.NO_DATE), sections.keys.toList())
    }

    @Test
    fun higherPriorityFirstWithinSection() {
        val sections =
            groupTasks(
                listOf(
                    task("low", due = today, priority = Priority.LOW),
                    task("high", due = today, priority = Priority.HIGH),
                ),
                today,
            )
        assertEquals(listOf("high", "low"), sections.getValue(TaskSection.TODAY).map { it.id })
    }

    @Test
    fun todayAgendaExcludesFutureAndUndated() {
        val agenda =
            todayAgenda(
                listOf(task("later", due = LocalDate(2026, 12, 3)), task("someday"), task("asap", asap = true)),
                today,
            )
        assertEquals(listOf("asap"), agenda.map { it.id })
    }

    @Test
    fun progressAddsSubtasksAndChecklist() {
        assertEquals(Progress(3, 5), Progress(1, 2) + Progress(2, 3))
        assertEquals(0f, Progress.NONE.fraction)
    }

    @Test
    fun todayAgendaCanBeNarrowed() {
        val tasks =
            listOf(
                task("late", due = LocalDate(2026, 11, 20)),
                task("due-today", due = today),
                task("asap", asap = true),
                task("later", due = LocalDate(2026, 12, 3)),
            )
        assertEquals(listOf("late", "due-today", "asap"), todayAgenda(tasks, today).map { it.id })
        assertEquals(listOf("late"), todayAgenda(tasks, today, AgendaFilter.OVERDUE_ONLY).map { it.id })
        assertEquals(
            listOf("due-today", "asap"),
            todayAgenda(tasks, today, AgendaFilter.WITHOUT_OVERDUE).map { it.id },
        )
        assertEquals(emptyList(), todayAgenda(emptyList(), today, AgendaFilter.OVERDUE_ONLY))
    }

    @Test
    fun finishedAndPutAsideTasksEachHaveTheirOwnSection() {
        assertEquals(TaskSection.COMPLETED, sectionOf(task("a", state = TaskState.COMPLETED), today))
        assertEquals(TaskSection.CANCELLED, sectionOf(task("b", state = TaskState.CANCELLED), today))
        assertEquals(TaskSection.ARCHIVED, sectionOf(task("c", state = TaskState.ARCHIVED), today))
    }

    @Test
    fun blockedTasksSitApartUnlessAlreadyDue() {
        assertEquals(TaskSection.ON_HOLD, sectionOf(task("a", state = TaskState.BLOCKED), today))
        assertEquals(
            TaskSection.ON_HOLD,
            sectionOf(
                task("b", due = today.plus(3, kotlinx.datetime.DateTimeUnit.DAY), state = TaskState.WAITING),
                today,
            ),
        )
        assertEquals(TaskSection.TODAY, sectionOf(task("c", due = today, state = TaskState.BLOCKED), today))
        assertEquals(
            TaskSection.OVERDUE,
            sectionOf(
                task("d", due = today.minus(1, kotlinx.datetime.DateTimeUnit.DAY), state = TaskState.WAITING),
                today,
            ),
        )
    }

    @Test
    fun aTaskToReviewSitsApartInTheListButNotInToday() {
        val imported = task("a", due = today).copy(needsReview = true)

        assertEquals(TaskSection.TO_REVIEW, sectionOf(imported, today))
        assertEquals(listOf(imported), todayAgenda(listOf(imported), today))
        assertEquals(TaskSection.COMPLETED, sectionOf(imported.copy(state = TaskState.COMPLETED), today))
    }
}
