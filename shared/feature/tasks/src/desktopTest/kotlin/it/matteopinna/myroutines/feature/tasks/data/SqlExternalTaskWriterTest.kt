package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.task.ExternalTaskChange
import it.matteopinna.myroutines.core.task.ImportedTask
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatFrequency
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SqlExternalTaskWriterTest : RecurrenceAndDependencyFixture() {
    private val writer = SqlExternalTaskWriter(database, outbox, ids, clock, SystemZoneProvider, dispatchers, tasks)

    private fun row(id: String) = database.taskQueries.selectById(id).executeAsOne()

    @Test
    fun creatingTwiceMakesOneTaskWithItsParent() =
        runTest {
            val parent = ImportedTask("p", null, "Madre", "", null, priority = 2)
            writer.create(parent)
            writer.create(parent.copy(title = "altra"))
            writer.create(ImportedTask("c", "p", "Figlia", "note", "2026-12-01"))
            // A subtask cannot hold another one: it arrives on its own.
            writer.create(ImportedTask("g", "c", "Nipote", "", null))

            assertEquals("Madre", row("p").title)
            assertEquals(2, row("p").priority)
            assertEquals("p", row("c").parent_id)
            assertNull(row("g").parent_id)
        }

    @Test
    fun aChangedDeadlineKeepsThePassedOneAndDropsALaterStart() =
        runTest {
            val id = create("a", due = LocalDate(2026, 11, 20))

            writer.change(id, ExternalTaskChange(dueChanged = true, dueDate = "2026-11-30"))

            assertEquals("2026-11-30", row(id).due_date)
            assertEquals("2026-11-20", row(id).original_due_date)
            assertEquals("a", row(id).title)

            tasks.updateDetails(
                id,
                TaskDetails(title = "a", dueDate = LocalDate(2026, 12, 9), startDate = LocalDate(2026, 12, 5)),
            )
            writer.change(id, ExternalTaskChange(dueChanged = true, dueDate = "2026-12-01"))
            assertNull(row(id).start_date)
        }

    @Test
    fun completingFromOutsideMovesASeriesOn() =
        runTest {
            val id = create("ogni giorno")
            series.setRule(id, RecurrenceRule(RepeatFrequency.DAILY))

            writer.change(id, ExternalTaskChange(completed = true))
            writer.change(id, ExternalTaskChange(completed = true))

            assertEquals("COMPLETED", row(id).state)
            assertEquals(1, open().count { it.title == "ogni giorno" })
        }

    @Test
    fun anImportedTaskIsToReviewUntilEditedInTheApp() =
        runTest {
            writer.create(ImportedTask("i", null, "Da Google", "", null, needsReview = true))
            assertEquals(1, row("i").needs_review)

            writer.change("i", ExternalTaskChange(title = "cambiata su Google"))
            assertEquals(1, row("i").needs_review)

            tasks.updateDetails("i", TaskDetails(title = "sistemata"))
            assertEquals(0, row("i").needs_review)
        }

    @Test
    fun trashingTakesTheSubtasks() =
        runTest {
            writer.create(ImportedTask("p", null, "Madre", "", null))
            writer.create(ImportedTask("c", "p", "Figlia", "", null))

            writer.trash("p")

            assertNotNull(row("c").deleted_at)
        }
}
