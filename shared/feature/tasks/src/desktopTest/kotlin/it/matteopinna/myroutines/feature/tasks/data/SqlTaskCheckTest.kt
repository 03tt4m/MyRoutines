package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.presentation.MemoryStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class SqlTaskCheckTest : RecurrenceAndDependencyFixture() {
    private val check =
        SqlTaskCheck(tasks, ParentCompletionSettings(MemoryStore()), database, dispatchers, clock, SystemZoneProvider)

    @Test
    fun aPlainTaskIsCompletedAndReopened() =
        runTest {
            val id = create("a")

            assertEquals(Outcome.Success(true), check.complete(id))
            assertEquals(setOf(id), check.observeDone().first())

            check.reopen(id)
            assertEquals(emptySet(), check.observeDone().first())
        }

    @Test
    fun whatNeedsAQuestionIsLeftToThePage() =
        runTest {
            val parent = create("madre")
            tasks.create(TaskDetails(title = "figlia"), parent)

            assertEquals(Outcome.Success(false), check.complete(parent))
            assertEquals(Outcome.Success(false), check.complete("mai esistita"))
            assertEquals(emptySet(), check.observeDone().first())
        }

    @Test
    fun aTaskPlannedForLaterIsLeftToThePage() =
        runTest {
            val later = tasks.create(TaskDetails(title = "dopo", plannedDate = LocalDate(2099, 1, 1)))
            val id = assertIs<Outcome.Success<String>>(later).value

            assertEquals(Outcome.Success(false), check.complete(id))
        }
}
