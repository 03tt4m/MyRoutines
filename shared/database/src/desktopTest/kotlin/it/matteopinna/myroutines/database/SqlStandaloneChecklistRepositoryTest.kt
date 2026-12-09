package it.matteopinna.myroutines.database

import it.matteopinna.myroutines.core.error.Outcome
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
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

    @Test
    fun contextNotesAndResetPersist() =
        runTest {
            val id = create("Valigia")
            val stored = checklists.observe(id).first()!!
            assertEquals(ChecklistReset.MANUAL, stored.resetEvery)

            checklists.save(stored.copy(context = "Viaggi", notes = "Solo weekend", resetEvery = ChecklistReset.WEEKLY))

            val back = checklists.observe(id).first()!!
            assertEquals("Viaggi", back.context)
            assertEquals("Solo weekend", back.notes)
            assertEquals(ChecklistReset.WEEKLY, back.resetEvery)
        }

    @Test
    fun progressCountsTickedAndTotalItems() =
        runTest {
            val list = create("Spesa")
            val other = create("Vuota")
            val milk = add(list, "Latte", 1)
            add(list, "Pane", 2)
            checklists.setItemDone(milk, true)

            val progress = checklists.observeProgress().first()
            assertEquals(ChecklistProgress(done = 1, total = 2), progress[list])
            assertNull(progress[other])
        }

    @Test
    fun dailyListIsClearedOncePerDayAndManualNeverAutomatically() =
        runTest {
            val daily = create("Mattina")
            val manual = create("Spesa")
            checklists.save(checklists.observe(daily).first()!!.copy(resetEvery = ChecklistReset.DAILY))
            val a = add(daily, "Acqua", 1)
            val b = add(manual, "Latte", 1)
            checklists.setItemDone(a, true)
            checklists.setItemDone(b, true)

            val monday = LocalDate(2026, 12, 7)
            checklists.resetDue(monday)
            assertEquals(listOf(false), checklists.observeItems(daily).first().map { it.done })
            assertEquals(listOf(true), checklists.observeItems(manual).first().map { it.done })

            // Ticked again the same day: a second pass leaves it alone.
            checklists.setItemDone(a, true)
            checklists.resetDue(monday)
            assertEquals(listOf(true), checklists.observeItems(daily).first().map { it.done })

            checklists.resetDue(monday.plus(1, DateTimeUnit.DAY))
            assertEquals(listOf(false), checklists.observeItems(daily).first().map { it.done })
        }

    @Test
    fun weeklyListIsClearedOnlyWhenANewWeekStarts() =
        runTest {
            val list = create("Casa")
            checklists.save(checklists.observe(list).first()!!.copy(resetEvery = ChecklistReset.WEEKLY))
            val item = add(list, "Pulizie", 1)
            val monday = LocalDate(2026, 12, 7)

            checklists.setItemDone(item, true)
            checklists.resetDue(monday)
            checklists.setItemDone(item, true)
            checklists.resetDue(monday.plus(6, DateTimeUnit.DAY))
            assertEquals(listOf(true), checklists.observeItems(list).first().map { it.done })

            checklists.resetDue(monday.plus(7, DateTimeUnit.DAY))
            assertEquals(listOf(false), checklists.observeItems(list).first().map { it.done })
        }
}
