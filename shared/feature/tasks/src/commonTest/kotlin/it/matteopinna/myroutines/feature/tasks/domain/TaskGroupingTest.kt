package it.matteopinna.myroutines.feature.tasks.domain

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class TaskGroupingTest {
    private val today = LocalDate(2026, 11, 28)

    private fun task(
        id: String,
        priority: Priority = Priority.NONE,
        state: TaskState = TaskState.TODO,
        project: String? = null,
        estimate: Int? = null,
        completedAt: Long? = null,
    ) = Task(
        id = id,
        parentId = null,
        title = id,
        notes = "",
        state = state,
        priority = priority,
        asap = false,
        dueDate = null,
        hardDeadline = false,
        plannedDate = null,
        estimateMinutes = estimate,
        createdAt = Instant.fromEpochMilliseconds(id.hashCode().toLong()),
        completedAt = completedAt?.let(Instant::fromEpochMilliseconds),
        projectId = project,
    )

    private fun List<TaskGroup>.ids() = associate { group -> group.key to group.tasks.map { it.id } }

    @Test
    fun dateGroupingKeepsTheUsualSections() {
        val groups =
            groupTasksBy(listOf(task("a"), task("done", state = TaskState.COMPLETED)), today, TaskGrouping.DATE)
        assertEquals(
            listOf(GroupKey.Date(TaskSection.NO_DATE), GroupKey.Date(TaskSection.COMPLETED)),
            groups.map { it.key },
        )
    }

    @Test
    fun priorityGroupsGoFromHighToNoneAndClosedLast() {
        val groups =
            groupTasksBy(
                listOf(
                    task("none"),
                    task("high", Priority.HIGH),
                    task("low", Priority.LOW),
                    task("done", Priority.HIGH, TaskState.COMPLETED),
                ),
                today,
                TaskGrouping.PRIORITY,
            )
        assertEquals(
            listOf(
                GroupKey.ByPriority(Priority.HIGH),
                GroupKey.ByPriority(Priority.LOW),
                GroupKey.ByPriority(Priority.NONE),
                GroupKey.Closed,
            ),
            groups.map { it.key },
        )
        assertEquals(listOf("done"), groups.ids()[GroupKey.Closed])
    }

    @Test
    fun projectGroupsFollowTheProjectOrderAndUnknownProjectsCountAsNone() {
        val groups =
            groupTasksBy(
                listOf(task("b1", project = "b"), task("a1", project = "a"), task("x", project = "gone"), task("free")),
                today,
                TaskGrouping.PROJECT,
                projectOrder = listOf("a", "b"),
            )
        assertEquals(
            listOf(GroupKey.ByProject("a"), GroupKey.ByProject("b"), GroupKey.ByProject(null)),
            groups.map { it.key },
        )
        assertEquals(setOf("x", "free"), groups.ids().getValue(GroupKey.ByProject(null)).toSet())
    }

    @Test
    fun durationBucketsUseTheEstimate() {
        assertEquals(DurationBucket.NONE, DurationBucket.of(null))
        assertEquals(DurationBucket.NONE, DurationBucket.of(0))
        assertEquals(DurationBucket.QUICK, DurationBucket.of(15))
        assertEquals(DurationBucket.SHORT, DurationBucket.of(16))
        assertEquals(DurationBucket.SHORT, DurationBucket.of(60))
        assertEquals(DurationBucket.LONG, DurationBucket.of(61))
        val groups =
            groupTasksBy(listOf(task("long", estimate = 90), task("quick", estimate = 5)), today, TaskGrouping.DURATION)
        assertEquals(
            listOf(GroupKey.ByDuration(DurationBucket.QUICK), GroupKey.ByDuration(DurationBucket.LONG)),
            groups.map { it.key },
        )
    }

    @Test
    fun stateGroupingGivesClosedStatesTheirOwnColumnsNewestFirst() {
        val groups =
            groupTasksBy(
                listOf(
                    task("old", state = TaskState.COMPLETED, completedAt = 1),
                    task("new", state = TaskState.COMPLETED, completedAt = 2),
                    task("doing", state = TaskState.IN_PROGRESS),
                    task("dropped", state = TaskState.CANCELLED),
                ),
                today,
                TaskGrouping.STATE,
            )
        assertEquals(
            listOf(
                GroupKey.ByState(TaskState.IN_PROGRESS),
                GroupKey.ByState(TaskState.COMPLETED),
                GroupKey.ByState(TaskState.CANCELLED),
            ),
            groups.map { it.key },
        )
        assertEquals(listOf("new", "old"), groups.ids()[GroupKey.ByState(TaskState.COMPLETED)])
    }

    @Test
    fun customFieldGroupsFollowValueOrderThenMissingAndClosed() {
        val groups =
            groupTasksBy(
                listOf(
                    task("ready"),
                    task("done"),
                    task("missing"),
                    task("closed", state = TaskState.COMPLETED, completedAt = 1),
                ),
                today,
                TaskGrouping.CUSTOM_FIELD,
                customFieldGrouping =
                    CustomFieldGrouping(
                        fieldId = "status",
                        valuesByTask = mapOf("ready" to "Ready", "done" to "Done", "closed" to "Ready"),
                        valueOrder = listOf("Done", "Ready"),
                    ),
            )
        assertEquals(
            listOf(
                GroupKey.ByCustomField("status", "Done"),
                GroupKey.ByCustomField("status", "Ready"),
                GroupKey.ByCustomField("status", null),
                GroupKey.Closed,
            ),
            groups.map { it.key },
        )
        assertEquals(listOf("missing"), groups.ids()[GroupKey.ByCustomField("status", null)])
        assertEquals(listOf("closed"), groups.ids()[GroupKey.Closed])
        assertTrue(moveTargets(task("ready"), TaskGrouping.CUSTOM_FIELD).isEmpty())
    }

    @Test
    fun openTasksInAGroupAreOrderedByPriority() {
        val groups =
            groupTasksBy(
                listOf(task("low", Priority.LOW, project = "p"), task("high", Priority.HIGH, project = "p")),
                today,
                TaskGrouping.PROJECT,
                projectOrder = listOf("p"),
            )
        assertEquals(listOf("high", "low"), groups.single().tasks.map { it.id })
    }

    @Test
    fun onlyFieldGroupingsOfferMovesAndNeverTheCurrentGroup() {
        val t = task("t", Priority.LOW, project = "a")
        assertTrue(moveTargets(t, TaskGrouping.DATE).isEmpty())
        assertTrue(moveTargets(t, TaskGrouping.DURATION).isEmpty())
        val byPriority = moveTargets(t, TaskGrouping.PRIORITY)
        assertTrue(GroupKey.ByPriority(Priority.LOW) !in byPriority)
        assertTrue(GroupKey.Closed in byPriority)
        assertEquals(
            listOf(GroupKey.ByProject("b"), GroupKey.ByProject(null), GroupKey.Closed),
            moveTargets(t, TaskGrouping.PROJECT, listOf("a", "b")),
        )
        assertTrue(GroupKey.ByState(TaskState.TODO) !in moveTargets(t, TaskGrouping.STATE))
    }

    @Test
    fun planMoveChangesOneFieldAndReopensClosedTasks() {
        val open = task("t", Priority.LOW, project = "a")
        val toHigh = assertIs<TaskMove.ToFields>(planMove(open, GroupKey.ByPriority(Priority.HIGH)))
        assertEquals(Priority.HIGH, toHigh.details.priority)
        assertEquals("a", toHigh.details.projectId)
        assertEquals(false, toHigh.reopen)

        val done = task("d", state = TaskState.COMPLETED, project = "a")
        val back = assertIs<TaskMove.ToFields>(planMove(done, GroupKey.ByProject("b")))
        assertEquals("b", back.details.projectId)
        assertEquals(true, back.reopen)

        assertEquals(TaskMove.Complete, planMove(open, GroupKey.Closed))
        assertEquals(TaskMove.Complete, planMove(open, GroupKey.ByState(TaskState.COMPLETED)))
        assertEquals(TaskMove.ToState(TaskState.WAITING), planMove(open, GroupKey.ByState(TaskState.WAITING)))
        assertNull(planMove(open, GroupKey.ByPriority(Priority.LOW)))
        assertNull(planMove(open, GroupKey.ByDuration(DurationBucket.QUICK)))
    }
}
