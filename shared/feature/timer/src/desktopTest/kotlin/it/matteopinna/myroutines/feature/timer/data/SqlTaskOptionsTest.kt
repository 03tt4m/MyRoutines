package it.matteopinna.myroutines.feature.timer.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SqlTaskOptionsTest : SqlTimerRepositoryFixture() {
    private val options = SqlTaskOptions(database, dispatchers)

    private fun insert(id: String, state: String = "TODO", parentId: String? = null) {
        database.taskQueries.insert(
            id,
            parentId,
            id,
            "",
            state,
            0,
            0,
            null,
            0,
            null,
            null,
            0,
            null,
            1,
            1,
            null,
            null,
            "TARGET",
            null,
            null,
        )
    }

    @Test
    fun onlyOpenTasksAreOfferedWithSubtasksAfterTheOthers() =
        runTest {
            insert("padre")
            insert("figlio", parentId = "padre")
            insert("fatta", state = "COMPLETED")
            insert("annullata", state = "CANCELLED")

            val open = options.observeOpen().first()

            assertEquals(listOf("padre" to false, "figlio" to true), open.map { it.id to it.isSubtask })
        }
}
