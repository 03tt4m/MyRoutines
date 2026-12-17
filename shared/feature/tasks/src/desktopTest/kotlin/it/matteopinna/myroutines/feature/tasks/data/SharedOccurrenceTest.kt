package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatFrequency
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class SharedOccurrenceTest : RecurrenceAndDependencyFixture() {
    private val tomorrow = MONDAY.plus(1, DateTimeUnit.DAY)

    private suspend fun daily(): String {
        val id = create("Antibiotico")
        series.setRule(id, RecurrenceRule(RepeatFrequency.DAILY))
        return database.taskQueries
            .selectById(id)
            .executeAsOne()
            .recurrence_id!!
    }

    private fun on(recurrenceId: String) =
        database.taskQueries
            .selectOccurrences(recurrenceId)
            .executeAsList()
            .filter { it.occurrence_date == tomorrow.toString() }

    private fun make(recurrenceId: String): String =
        database.transactionWithResult { recurrences.createOccurrence(recurrenceId, tomorrow)!!.id }

    private fun remove(id: String) {
        driver.execute(null, "DELETE FROM task_state_change WHERE task_id = '$id'", 0)
        driver.execute(null, "DELETE FROM task WHERE id = '$id'", 0)
    }

    @Test
    fun theSameRepetitionGetsTheSameIdOnEveryDevice() =
        runTest {
            val recurrenceId = daily()
            val first = make(recurrenceId)
            // What another device, which has not received that row yet, would do.
            remove(first)

            assertEquals(first, make(recurrenceId))
        }

    @Test
    fun aRepetitionDeletedIsNotCreatedOverItself() =
        runTest {
            val recurrenceId = daily()
            val first = make(recurrenceId)
            database.taskQueries.setDeleted(deletedAt = 1, updatedAt = 1, id = first)

            assertNotEquals(first, make(recurrenceId))
        }

    @Test
    fun doublesAlreadyThereLeaveOnlyTheCompletedOne() =
        runTest {
            val recurrenceId = daily()
            val kept = make(recurrenceId)
            val row = database.taskQueries.selectById(kept).executeAsOne()
            database.taskQueries.insertOccurrence(
                "zz-double",
                null,
                row.title,
                row.notes,
                TaskState.COMPLETED.name,
                row.priority,
                row.asap,
                row.due_date,
                row.hard_deadline,
                row.planned_date,
                row.estimate_minutes,
                row.position,
                null,
                row.created_at,
                row.updated_at,
                row.project_id,
                row.category_id,
                row.tier,
                recurrenceId,
                row.occurrence_date,
            )

            maintenance.run()

            assertEquals(listOf("zz-double"), on(recurrenceId).map { it.id })
        }
}
