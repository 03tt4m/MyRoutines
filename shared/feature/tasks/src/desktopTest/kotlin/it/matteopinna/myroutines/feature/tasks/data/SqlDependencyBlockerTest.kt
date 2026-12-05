package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.feature.tasks.domain.DependencyNode
import it.matteopinna.myroutines.feature.tasks.domain.DependencyOperator
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SqlDependencyBlockerTest : RecurrenceAndDependencyFixture() {
    private val blocker = SqlDependencyBlocker(database, dispatchers)

    private suspend fun waitingFor(task: String, prerequisite: String) {
        val tree = DependencyNode.Group(DependencyOperator.AND, listOf(DependencyNode.Task(prerequisite)))
        dependencies.saveTree(task, tree)
    }

    private suspend fun blocked() = blocker.observeBlocked().first()

    @Test
    fun aTaskIsBlockedUntilItsPrerequisiteCloses() =
        runTest {
            val first = create("Prima")
            val second = create("Dopo")
            waitingFor(second, first)
            assertEquals(setOf(second), blocked())

            tasks.setState(first, TaskState.COMPLETED)

            assertTrue(blocked().isEmpty())
        }

    @Test
    fun removingTheTreeFreesTheTask() =
        runTest {
            val first = create("Prima")
            val second = create("Dopo")
            waitingFor(second, first)

            dependencies.saveTree(second, null)

            assertTrue(blocked().isEmpty())
        }
}
