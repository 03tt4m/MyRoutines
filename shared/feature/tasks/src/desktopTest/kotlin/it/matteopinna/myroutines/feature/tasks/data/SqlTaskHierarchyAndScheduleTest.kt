package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskSize
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.asFixedEstimate
import it.matteopinna.myroutines.feature.tasks.domain.asRangeEstimate
import it.matteopinna.myroutines.feature.tasks.domain.details
import it.matteopinna.myroutines.feature.tasks.domain.storableOver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class SqlTaskHierarchyAndScheduleTest : SqlTaskRepositoryFixture() {
    @Test
    fun setParentRejectsSelfAndDescendant() =
        runTest {
            val parent = (tasks.create(TaskDetails(title = "Parent")) as Outcome.Success<String>).value
            val child = (tasks.create(TaskDetails(title = "Child")) as Outcome.Success<String>).value
            assertIs<Outcome.Success<Unit>>(tasks.setParent(child, parent))

            // A task cannot be its own parent.
            assertIs<Outcome.Failure>(tasks.setParent(parent, parent))
            // A parent cannot be a descendant of the task.
            assertIs<Outcome.Failure>(tasks.setParent(parent, child))
        }

    @Test
    fun setParentRejectsSecondLevel() =
        runTest {
            val grandparent = (tasks.create(TaskDetails(title = "Grandparent")) as Outcome.Success<String>).value
            val parent = (tasks.create(TaskDetails(title = "Parent")) as Outcome.Success<String>).value
            val child = (tasks.create(TaskDetails(title = "Child")) as Outcome.Success<String>).value
            assertIs<Outcome.Success<Unit>>(tasks.setParent(parent, grandparent))

            // Parent is already a subtask: child cannot go under it (one level only).
            assertIs<Outcome.Failure>(tasks.setParent(child, parent))
        }

    @Test
    fun completeWithChildrenCompletesOnlyOpenChildrenAndRecordsHistory() =
        runTest {
            val parent = (tasks.create(TaskDetails(title = "Parent")) as Outcome.Success<String>).value
            val openChild =
                (
                    tasks.create(
                        TaskDetails(title = "Open"),
                        parentId = parent,
                    ) as Outcome.Success<String>
                ).value
            val doneChild =
                (
                    tasks.create(
                        TaskDetails(title = "Done"),
                        parentId = parent,
                    ) as Outcome.Success<String>
                ).value
            tasks.setState(doneChild, TaskState.COMPLETED)

            assertIs<Outcome.Success<Unit>>(tasks.completeWithChildren(parent))

            // Parent and open child are completed; the already-done child stays completed.
            assertEquals(TaskState.COMPLETED, tasks.observeTask(parent).first()?.state)
            assertEquals(TaskState.COMPLETED, tasks.observeTask(openChild).first()?.state)
            assertEquals(TaskState.COMPLETED, tasks.observeTask(doneChild).first()?.state)

            // History recorded for parent and open child (done child already had its own).
            val parentHistory =
                database.taskStateChangeQueries
                    .selectForTask(
                        parent,
                    ).executeAsList()
                    .map { it.to_state }
            val openHistory =
                database.taskStateChangeQueries
                    .selectForTask(
                        openChild,
                    ).executeAsList()
                    .map { it.to_state }
            assertEquals(listOf("TODO", "COMPLETED"), parentHistory)
            assertEquals(listOf("TODO", "COMPLETED"), openHistory)
        }

    @Test
    fun stateReasonIsSavedAndReadBack() =
        runTest {
            val id = (tasks.create(TaskDetails(title = "Task")) as Outcome.Success<String>).value
            assertIs<Outcome.Success<Unit>>(tasks.setState(id, TaskState.CANCELLED, "Non serve più"))
            val history = tasks.observeStateHistory(id).first()
            assertEquals(2, history.size)
            assertEquals(TaskState.CANCELLED, history.last().toState)
            assertEquals("Non serve più", history.last().reason)
        }

    @Test
    fun scheduleAndEffortAreSavedReadBackAndCleared() =
        runTest {
            val id = assertIs<Outcome.Success<String>>(tasks.create(schedule)).value
            val created = tasks.observeTopLevel().first().single()
            assertEquals(schedule.copy(size = TaskSize.TIMED), created.details())
            assertEquals(60, created.expectedMinutes)
            assertEquals(
                1,
                database.taskQueries
                    .selectById(id)
                    .executeAsOne()
                    .version,
            )
            assertEquals(1, pendingSync())

            val cleared = TaskDetails(title = "Tesi")
            assertIs<Outcome.Success<Unit>>(tasks.updateDetails(id, cleared))
            assertEquals(
                cleared,
                tasks
                    .observeTopLevel()
                    .first()
                    .single()
                    .details(),
            )
        }

    @Test
    fun scheduleRulesAreChecked() =
        runTest {
            val reason = { outcome: Outcome<*> -> ((outcome as Outcome.Failure).error as AppError.Validation).reason }
            val day = LocalDate(2026, 12, 20)
            val base = TaskDetails(title = "x", dueDate = day)
            val before = AppError.Validation.Reason.END_BEFORE_START
            val range = AppError.Validation.Reason.OUT_OF_RANGE
            assertEquals(before, reason(tasks.create(base.copy(startDate = LocalDate(2026, 12, 21)))))
            assertEquals(before, reason(tasks.create(base.copy(estimateMinMinutes = 31, estimateMaxMinutes = 30))))
            assertEquals(range, reason(tasks.create(base.copy(estimateMinMinutes = 0))))
            assertEquals(range, reason(tasks.create(base.copy(estimateMaxMinutes = -5))))
            assertEquals(range, reason(tasks.create(base.copy(difficulty = 0))))
            assertEquals(range, reason(tasks.create(base.copy(difficulty = 6))))
            // The limits themselves are fine, and so is a start without a deadline.
            assertIs<Outcome.Success<String>>(
                tasks.create(
                    base.copy(startDate = day, estimateMinMinutes = 1, estimateMaxMinutes = 1, difficulty = 1),
                ),
            )
            assertIs<Outcome.Success<String>>(tasks.create(TaskDetails(title = "y", startDate = day, difficulty = 5)))
        }

    @Test
    fun aStartAlreadyAfterTheDeadlineDoesNotBlockOtherEdits() =
        runTest {
            val id = assertIs<Outcome.Success<String>>(tasks.create(schedule)).value
            // What an older version on another device can leave behind: it moves the deadline only.
            driver.execute(null, "UPDATE task SET due_date = '2026-12-01' WHERE id = '$id'", 0)
            val stored = tasks.observeTask(id).first()!!

            assertIs<Outcome.Success<Unit>>(tasks.updateDetails(id, stored.details().copy(title = "Tesi 2")))
            assertIs<Outcome.Failure>(
                tasks.updateDetails(id, stored.details().copy(startDate = LocalDate(2026, 12, 5))),
            )
            assertIs<Outcome.Success<Unit>>(tasks.updateDetails(id, stored.details().copy(startDate = null)))
        }

    @Test
    fun fieldsThatContradictEachOtherKeepTheStoredValues() =
        runTest {
            val id = assertIs<Outcome.Success<String>>(tasks.create(schedule)).value
            val stored = tasks.observeTask(id).first()!!
            val typing =
                stored.details().copy(title = "Nuovo", startDate = LocalDate(2026, 12, 25), estimateMaxMinutes = 9)

            val storable = typing.storableOver(stored)

            assertEquals(stored.details().copy(title = "Nuovo"), storable)
            assertIs<Outcome.Success<Unit>>(tasks.updateDetails(id, storable))
        }

    @Test
    fun theEstimateIsEitherFixedOrARange() {
        val fixed = TaskDetails(title = "x", estimateMinutes = 40)
        val range = fixed.asRangeEstimate()
        assertEquals(TaskDetails(title = "x", estimateMinMinutes = 40), range)
        assertEquals(fixed, range.asFixedEstimate())
        assertEquals(46, range.copy(estimateMaxMinutes = 51).asFixedEstimate().estimateMinutes)
        assertNull(TaskDetails(title = "x").asRangeEstimate().asFixedEstimate().estimateMinutes)
        assertNull(TaskDetails(title = "x", estimateMinutes = 0).asRangeEstimate().estimateMinMinutes)
    }
}
