package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import it.matteopinna.myroutines.feature.calendar.domain.planner.Candidate
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayPlan
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlanTier
import it.matteopinna.myroutines.feature.calendar.domain.planner.ProposedBlock
import it.matteopinna.myroutines.feature.calendar.domain.planner.Scored
import it.matteopinna.myroutines.feature.calendar.presentation.planner.isStoredAs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Two devices that write the same plan of the day before syncing make one set of blocks (E-A9-1). */
class PlannerBlockIdsTest {
    private val phone = object : SqlCalendarRepositoriesFixture() {}
    private val pc = object : SqlCalendarRepositoriesFixture() {}
    private val day = phone.monday

    private fun block(task: String, from: Int, to: Int) =
        CalendarEvent(
            id = "",
            title = task,
            startDate = day,
            startTime = LocalTime(from, 0),
            endTime = LocalTime(to, 0),
            kind = EventKind.BLOCK,
            timeZone = phone.rome,
            taskId = task,
        )

    private suspend fun SqlCalendarRepositoriesFixture.ids() =
        events
            .observeBetween(day, day)
            .first()
            .map { it.id }
            .sorted()

    @Test
    fun theSamePlanWrittenOnTwoDevicesHasTheSameRows() =
        runTest {
            val plan = listOf(block("Spesa", 9, 10), block("Tesi", 14, 16))

            phone.events.replacePlannerBlocks(day, 0, plan)
            pc.events.replacePlannerBlocks(day, 0, plan)

            assertEquals(2, phone.ids().size)
            assertEquals(phone.ids(), pc.ids())
        }

    @Test
    fun writingThePlanAgainKeepsItsRowsAndBringsBackOneThatWasRemoved() =
        runTest {
            phone.events.replacePlannerBlocks(day, 0, listOf(block("Spesa", 9, 10)))
            val first = phone.ids()
            phone.events.replacePlannerBlocks(day, 0, emptyList())
            phone.events.replacePlannerBlocks(day, 0, listOf(block("Spesa", 9, 10)))

            assertEquals(first, phone.ids())
        }

    @Test
    fun aDoubledBlockIsNotThePlanAlreadySaved() {
        val candidate =
            Candidate("Spesa", "Spesa", 0, false, null, false, null, 60, PlanTier.TARGET, false)
        val plan = DayPlan(listOf(ProposedBlock(Scored(candidate, emptyList()), 9 * 60, 10 * 60)), emptyList(), 0, 0, 0)

        assertTrue(plan.isStoredAs(listOf(block("Spesa", 9, 10))))
        assertFalse(plan.isStoredAs(listOf(block("Spesa", 9, 10), block("Spesa", 9, 10))))
    }
}
