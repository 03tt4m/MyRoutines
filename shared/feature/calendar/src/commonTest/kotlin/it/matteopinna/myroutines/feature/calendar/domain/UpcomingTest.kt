package it.matteopinna.myroutines.feature.calendar.domain

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class UpcomingTest {
    private val now = LocalDateTime(2026, 12, 6, 12, 0)

    private fun item(key: String, start: String, end: String, allDay: Boolean = false, done: Boolean = false) =
        CalendarItem(
            key = key,
            ref = ItemRef.Google(key),
            type = ItemType.EVENT,
            title = key,
            start = LocalDateTime.parse(start),
            end = LocalDateTime.parse(end),
            allDay = allDay,
            done = done,
        )

    private fun keys(vararg items: CalendarItem, limit: Int = 10) =
        upcomingItems(items.toList(), now, limit).map { it.key }

    @Test
    fun whatIsOverOrDoneIsLeftOut() {
        val over = item("over", "2026-12-06T10:00", "2026-12-06T12:00")
        val running = item("running", "2026-12-06T11:00", "2026-12-06T13:00")
        val done = item("done", "2026-12-06T15:00", "2026-12-06T16:00", done = true)

        assertEquals(listOf("running"), keys(over, running, done))
    }

    @Test
    fun anAllDayItemCountsUntilItsLastDayAndComesBeforeTheTimedOnes() {
        val today = item("today", "2026-12-06T00:00", "2026-12-06T00:00", allDay = true)
        val yesterday = item("yesterday", "2026-12-05T00:00", "2026-12-05T00:00", allDay = true)
        val later = item("later", "2026-12-06T18:00", "2026-12-06T19:00")
        val tomorrow = item("tomorrow", "2026-12-07T08:00", "2026-12-07T09:00")

        assertEquals(listOf("today", "later", "tomorrow"), keys(tomorrow, later, today, yesterday))
        assertEquals(listOf("today"), keys(tomorrow, later, today, limit = 1))
    }
}
