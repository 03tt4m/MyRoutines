package it.matteopinna.myroutines.feature.tasks.domain

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class TaskBatchTest {
    private val today = LocalDate(2026, 11, 26)

    private fun task(
        id: String,
        state: TaskState = TaskState.TODO,
        priority: Priority = Priority.NONE,
        due: LocalDate? = null,
        projectId: String? = null,
        tier: Tier = Tier.TARGET,
    ) = Task(
        id = id,
        parentId = null,
        title = id,
        notes = "",
        state = state,
        priority = priority,
        asap = false,
        dueDate = due,
        hardDeadline = false,
        plannedDate = null,
        estimateMinutes = null,
        createdAt = Instant.fromEpochMilliseconds(0),
        completedAt = null,
        projectId = projectId,
        tier = tier,
    )

    @Test
    fun completeSkipsTasksAlreadyDone() {
        val preview = previewBatch(BatchAction.Complete, listOf(task("a"), task("b", state = TaskState.COMPLETED)))
        assertEquals(listOf("a"), preview.affected.map { it.id })
        assertEquals(listOf("b"), preview.unchanged.map { it.id })
    }

    @Test
    fun reopenOnlyTouchesCompletedTasks() {
        val preview = previewBatch(BatchAction.Reopen, listOf(task("a"), task("b", state = TaskState.COMPLETED)))
        assertEquals(listOf("b"), preview.affected.map { it.id })
    }

    @Test
    fun deleteAffectsEverything() {
        val preview = previewBatch(BatchAction.Delete, listOf(task("a"), task("b", state = TaskState.COMPLETED)))
        assertEquals(2, preview.affected.size)
        assertTrue(preview.unchanged.isEmpty())
    }

    @Test
    fun fieldActionsSkipTasksThatAlreadyMatch() {
        val tasks =
            listOf(task("a", priority = Priority.HIGH, due = today, projectId = "p", tier = Tier.OPTIONAL), task("b"))
        assertEquals(listOf("b"), previewBatch(BatchAction.SetPriority(Priority.HIGH), tasks).affected.map { it.id })
        assertEquals(listOf("b"), previewBatch(BatchAction.SetDueDate(today), tasks).affected.map { it.id })
        assertEquals(listOf("a"), previewBatch(BatchAction.SetDueDate(null), tasks).affected.map { it.id })
        assertEquals(listOf("b"), previewBatch(BatchAction.MoveToProject("p"), tasks).affected.map { it.id })
        assertEquals(listOf("b"), previewBatch(BatchAction.SetTier(Tier.OPTIONAL), tasks).affected.map { it.id })
    }

    @Test
    fun emptyAffectedIsNoOp() {
        assertTrue(previewBatch(BatchAction.Complete, listOf(task("a", state = TaskState.COMPLETED))).isNoOp)
    }

    @Test
    fun applyToChangesOnlyTheTargetField() {
        val original = task("a", priority = Priority.LOW, due = today, projectId = "p")
        val changed = BatchAction.SetPriority(Priority.HIGH).applyTo(original)
        assertEquals(original.details().copy(priority = Priority.HIGH), changed)
        assertEquals("p", BatchAction.SetDueDate(null).applyTo(original)?.projectId)
        assertNull(BatchAction.SetDueDate(null).applyTo(original)?.dueDate)
        assertNull(BatchAction.Complete.applyTo(original))
    }
}
