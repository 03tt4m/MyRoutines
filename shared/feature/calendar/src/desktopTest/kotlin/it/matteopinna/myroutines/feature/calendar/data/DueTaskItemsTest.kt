package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DueTaskItemsTest : SqlCalendarRepositoriesFixture() {
    private fun insert(due: String?, planned: String?, minute: Int?, hard: Boolean = false) {
        database.taskQueries.insert(
            "t",
            null,
            "Bolletta",
            "",
            "TODO",
            0,
            0,
            due,
            if (hard) 1 else 0,
            planned,
            null,
            0,
            null,
            0,
            0,
            null,
            null,
            "TARGET",
            null,
            null,
        )
        database.taskQueries.setKind("NORMAL", minute?.toLong(), null, 0, "t")
    }

    private suspend fun items() = feed.observe(monday, monday, rome).first().filter { it.title == "Bolletta" }

    @Test
    fun aTaskDueTodayWithoutATimeStaysAnAllDayMark() =
        runTest {
            insert(monday.toString(), null, null)

            val item = items().single()
            assertEquals(ItemType.DEADLINE, item.type)
            assertTrue(item.allDay)
        }

    @Test
    fun plannedWithATimeOnItsDeadlineDayItLeavesTheAllDayRow() =
        runTest {
            insert(monday.toString(), monday.toString(), 10 * 60, hard = true)

            val item = items().single()
            assertEquals(ItemType.PLANNED_TASK, item.type)
            assertFalse(item.allDay)
            assertTrue(item.hardDeadline)
        }

    @Test
    fun plannedWithoutATimeOnItsDeadlineDayIsStillOnlyTheDeadlineMark() =
        runTest {
            insert(monday.toString(), monday.toString(), null)

            assertEquals(ItemType.DEADLINE, items().single().type)
        }

    @Test
    fun plannedWithATimeBeforeTheDeadlineKeepsBothTheSlotAndTheDeadlineDay() =
        runTest {
            insert("2026-11-05", monday.toString(), 9 * 60)

            assertEquals(listOf(ItemType.PLANNED_TASK), items().map { it.type })
            val dueDay = LocalDate(2026, 11, 5)
            val onDue = feed.observe(dueDay, dueDay, rome).first().filter { it.title == "Bolletta" }
            assertEquals(listOf(ItemType.DEADLINE), onDue.map { it.type })
        }
}
