package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.feature.tasks.domain.TaskCompletionRule
import it.matteopinna.myroutines.feature.tasks.domain.TaskCriterion
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class SqlTaskCriteriaTest : SqlTaskRepositoryFixture() {
    @Test
    fun completionCriteriaAreMetByWhatThereIs() =
        runTest {
            val id = assertIs<Outcome.Success<String>>(tasks.create(TaskDetails(title = "Tesi"))).value
            val child =
                assertIs<Outcome.Success<String>>(
                    tasks.create(TaskDetails(title = "Indice"), parentId = id),
                ).value
            // No checklist and no estimate: only the open subtask holds it back.
            val rule = TaskCompletionRule(TaskCriterion.entries.toSet())
            tasks.setCompletionRule(id, rule)
            assertEquals(rule, tasks.observeCompletionRule(id).first())
            assertEquals(setOf(TaskCriterion.SUBTASKS), tasks.unmetCriteria(id))
            tasks.setState(child, TaskState.COMPLETED)
            assertEquals(emptySet(), tasks.unmetCriteria(id))
        }
}
