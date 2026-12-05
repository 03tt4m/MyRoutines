package it.matteopinna.myroutines.database

import it.matteopinna.myroutines.core.error.Outcome
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SqlStandaloneChecklistRepositoryTest : RepositoryFixture() {
    private val checklists = SqlStandaloneChecklistRepository(database, outbox, ids, dispatchers, clock)

    private suspend fun create(title: String): String =
        assertIs<Outcome.Success<String>>(checklists.save(StandaloneChecklist("", title, 0, 0, null, 1))).value

    private suspend fun add(checklistId: String, title: String, position: Int): String {
        val item = StandaloneChecklistItem("", checklistId, title, false, position, 0, 0, null, 1)
        return assertIs<Outcome.Success<String>>(checklists.saveItem(item)).value
    }

    @Test
    fun aListIsCreatedRenamedAndQueued() =
        runTest {
            val id = create("Spesa")
            val stored = checklists.observe(id).first()!!

            checklists.save(stored.copy(title = "Mercato"))

            assertEquals(listOf("Mercato"), checklists.observeAll().first().map { it.title })
            assertEquals(listOf(id, id), queued("standalone_checklist"))
        }

    @Test
    fun itemsComeInOrderAndCanBeTickedAndRemoved() =
        runTest {
            val list = create("Spesa")
            val second = add(list, "Latte", 2)
            val first = add(list, "Pane", 1)

            checklists.setItemDone(first, true)
            assertEquals(listOf(first, second), checklists.observeItems(list).first().map { it.id })
            assertTrue(
                checklists
                    .observeItems(list)
                    .first()
                    .first()
                    .done,
            )

            checklists.deleteItem(first)

            assertEquals(listOf(second), checklists.observeItems(list).first().map { it.id })
            assertEquals(first, queued("standalone_checklist_item").last())
        }

    @Test
    fun deletingAListRemovesItsItemsAndQueuesEveryDeletion() =
        runTest {
            val list = create("Spesa")
            val item = add(list, "Latte", 1)

            checklists.delete(list)

            assertNull(checklists.observe(list).first())
            assertTrue(checklists.observeItems(list).first().isEmpty())
            assertEquals(list, queued("standalone_checklist").last())
            assertEquals(listOf(item, item), queued("standalone_checklist_item"))
        }
}
