package it.matteopinna.myroutines.feature.calendar.domain

import it.matteopinna.myroutines.feature.calendar.presentation.dragToMove
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EventMoveTest {
    private val event =
        CalendarEvent(
            id = "e",
            title = "Lezione",
            startDate = LocalDate(2026, 11, 26),
            startTime = LocalTime(9, 0),
            endDate = LocalDate(2026, 11, 26),
            endTime = LocalTime(10, 30),
            timeZone = TimeZone.currentSystemDefault(),
        )

    @Test
    fun shiftsMinutesKeepingTheLength() {
        val moved = event.movedBy(0, 45)
        assertEquals(LocalTime(9, 45), moved.startTime)
        assertEquals(LocalTime(11, 15), moved.endTime)
    }

    @Test
    fun crossingMidnightChangesTheDate() {
        val moved = event.movedBy(0, 15 * 60)
        assertEquals(LocalDate(2026, 11, 27), moved.startDate)
        assertEquals(LocalTime(0, 0), moved.startTime)
        assertEquals(LocalTime(1, 30), moved.endTime)
        assertEquals(null, moved.validate())
    }

    @Test
    fun movesAcrossDays() {
        val moved = event.movedBy(-2, 0)
        assertEquals(LocalDate(2026, 11, 24), moved.startDate)
        assertEquals(LocalDate(2026, 11, 24), moved.endDate)
    }

    @Test
    fun allDayEventsOnlyChangeDay() {
        val allDay = event.copy(startTime = null, endTime = null, endDate = LocalDate(2026, 11, 27))
        val moved = allDay.movedBy(1, 90)
        assertEquals(LocalDate(2026, 11, 27), moved.startDate)
        assertEquals(LocalDate(2026, 11, 28), moved.endDate)
        assertTrue(moved.allDay)
    }

    @Test
    fun plannerBlockBecomesTheUsersWhenMoved() {
        val block = event.copy(kind = EventKind.BLOCK, origin = EventOrigin.PLANNER)
        assertEquals(EventOrigin.USER, block.movedBy(0, 15).origin)
    }

    @Test
    fun onlySingleEventsAreMovable() {
        fun item(type: ItemType, ref: ItemRef, recurring: Boolean = false) =
            CalendarItem(
                "k",
                ref,
                type,
                "t",
                LocalDate(2026, 11, 26).let { kotlinx.datetime.LocalDateTime(it, LocalTime(9, 0)) },
                LocalDate(2026, 11, 26).let { kotlinx.datetime.LocalDateTime(it, LocalTime(10, 0)) },
                false,
                recurring = recurring,
            )
        val day = LocalDate(2026, 11, 26)
        assertTrue(item(ItemType.EVENT, ItemRef.Event("e", day)).isMovable)
        assertTrue(item(ItemType.BLOCK, ItemRef.Event("e", day)).isMovable)
        assertFalse(item(ItemType.EVENT, ItemRef.Event("e", day), recurring = true).isMovable)
        // A task at a time can be dragged to another (ADR 0046); once done it stays.
        assertTrue(item(ItemType.PLANNED_TASK, ItemRef.Task("t")).isMovable)
        assertFalse(item(ItemType.PLANNED_TASK, ItemRef.Task("t")).copy(done = true).isMovable)
        assertFalse(item(ItemType.ACTIVITY, ItemRef.Activity("a")).isMovable)
        val google = item(ItemType.GOOGLE, ItemRef.Google("g"))
        assertFalse(google.isMovable)
        assertTrue(google.copy(editable = true).isMovable)
        assertTrue(google.copy(editable = true, recurring = true).isMovable)
    }

    @Test
    fun dragSnapsToQuarterHoursAndWholeColumns() {
        // 56 px per hour, 100 px per column.
        assertEquals(0 to 60, dragToMove(10f, 56f, 56f, 100f, columns = 3))
        assertEquals(1 to 15, dragToMove(70f, 14f, 56f, 100f, columns = 3))
        assertEquals(-1 to -30, dragToMove(-60f, -28f, 56f, 100f, columns = 3))
    }

    @Test
    fun dragInASingleDayViewNeverChangesDay() {
        assertEquals(0 to 0, dragToMove(500f, 1f, 56f, 100f, columns = 1))
    }
}
