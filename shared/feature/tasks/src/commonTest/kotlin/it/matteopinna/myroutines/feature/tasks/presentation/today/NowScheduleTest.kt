package it.matteopinna.myroutines.feature.tasks.presentation.today

import it.matteopinna.myroutines.designsystem.component.SlotSummary
import it.matteopinna.myroutines.designsystem.component.TimelineSlot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NowScheduleTest {
    private fun slot(
        title: String,
        start: Int,
        end: Int? = null,
    ) = TimelineSlot(title, start, summary = SlotSummary(title, start, end, emptyList()) {}) {}

    private val slots = listOf(slot("a", 540, 600), slot("b", 570, 630), slot("c", 900))

    @Test
    fun everythingGoingOnIsShownTogetherWithWhatComesNext() {
        val now = nowSchedule(slots, 580)

        assertEquals(listOf("a", "b"), now.current.map { it.title })
        assertEquals("c", now.next?.title)
    }

    @Test
    fun entryWithoutAnEndLastsHalfAnHour() {
        assertEquals(listOf("c"), nowSchedule(slots, 929).current.map { it.title })
        assertEquals(emptyList(), nowSchedule(slots, 930).current)
        assertNull(nowSchedule(slots, 930).next)
    }

    @Test
    fun nowLineFollowsEveryEntryAlreadyStarted() {
        assertEquals(2, nowLineIndex(slots, 600))
        assertEquals(0, nowLineIndex(slots, 100))
    }
}
