package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.details
import it.matteopinna.myroutines.feature.tasks.domain.storableOver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** ADR 0022: the "not before" day, the time in the ledger and the time left. */
class SqlTaskTimeLeftTest : SqlTaskRepositoryFixture() {
    private suspend fun create(details: TaskDetails) = (tasks.create(details) as Outcome.Success<String>).value

    private suspend fun task(id: String) = tasks.observeTask(id).first()!!

    private fun track(taskId: String, minutes: Long) {
        database.activityEntryQueries.insert(
            ids.newId(),
            "MANUAL",
            "Lavoro",
            taskId,
            null,
            0,
            minutes * 60_000,
            minutes * 60_000,
            0,
            "PARTIAL",
            "",
            "device",
            0,
            0,
            0,
            null,
            null,
        )
    }

    @Test
    fun ledgerTimeShortensWhatIsLeft() =
        runTest {
            val id = create(TaskDetails(title = "Tesi", estimateMinutes = 120))

            track(id, 45)

            assertEquals(45, task(id).timeLeft.trackedMinutes)
            assertEquals(75, task(id).remainingMinutes)
        }

    @Test
    fun aWrittenValueCountsFromTheMomentItIsWrittenAndSurvivesOtherEdits() =
        runTest {
            val id = create(TaskDetails(title = "Tesi", estimateMinutes = 120))
            track(id, 45)

            tasks.updateDetails(id, task(id).details().copy(remainingMinutes = 200))
            assertEquals(200, task(id).remainingMinutes)
            track(id, 30)
            tasks.updateDetails(id, task(id).details().copy(title = "Tesi, capitolo 2"))
            assertEquals(170, task(id).remainingMinutes)

            tasks.updateDetails(id, task(id).details().copy(remainingMinutes = null))
            assertEquals(45, task(id).remainingMinutes)
        }

    @Test
    fun theNotBeforeDayCannotPassTheDeadline() =
        runTest {
            val due = LocalDate(2026, 12, 20)
            val late = TaskDetails(title = "Tesi", dueDate = due, earliestDate = LocalDate(2026, 12, 21))
            assertIs<Outcome.Failure>(tasks.create(late))

            val id = create(late.copy(earliestDate = due))
            val stored = task(id)
            val typing = stored.details().copy(title = "Altro", earliestDate = LocalDate(2027, 1, 1))
            assertEquals(due, typing.storableOver(stored).earliestDate)
            assertEquals("Altro", typing.storableOver(stored).title)
        }

    @Test
    fun theNotBeforeDayHoldsBackTheTaskAndTravelsWithSync() =
        runTest {
            val id = create(TaskDetails(title = "Tesi", earliestDate = LocalDate(2026, 12, 15), remainingMinutes = 30))

            val stored = task(id)
            assertTrue(stored.hasNotStarted(LocalDate(2026, 12, 14)))
            assertEquals(30, stored.remainingMinutes)
            val payload =
                database.syncOutboxQueries
                    .selectSendable(10)
                    .executeAsList()
                    .last()
                    .payload
            assertTrue("\"earliestDate\":\"2026-12-15\"" in payload)
            assertTrue("\"remainingMinutes\":30" in payload)
        }
}
