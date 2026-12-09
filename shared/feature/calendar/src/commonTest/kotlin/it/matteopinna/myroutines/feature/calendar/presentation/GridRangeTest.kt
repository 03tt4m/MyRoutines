package it.matteopinna.myroutines.feature.calendar.presentation

import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.resizedBy
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GridRangeTest {
    private val day = LocalDate(2026, 12, 9)

    @Test
    fun aSingleQuarterIsTheShortestRange() {
        assertEquals(540..555, quarterRange(540, 540))
        assertEquals(540..555, quarterRange(545, 545))
    }

    @Test
    fun draggingUpAndDownGiveTheSameRange() {
        assertEquals(540..600, quarterRange(540, 590))
        assertEquals(540..600, quarterRange(590, 540))
    }

    @Test
    fun theLastQuarterOfTheDayStaysInside() {
        assertEquals(1425..1440, quarterRange(1439, 1439))
        assertEquals(1380..1440, quarterRange(1380, 1440))
    }

    @Test
    fun newSlotKeepsTheDraggedEnd() {
        val slot = NewSlot(LocalDateTime(day, LocalTime(9, 0)), LocalDateTime(day, LocalTime(10, 30)))
        assertEquals(slot, NewSlot.parse(slot.encode()))
    }

    @Test
    fun newSlotAcceptsAStartAloneAndRejectsGarbage() {
        assertEquals(NewSlot(LocalDateTime(day, LocalTime(9, 0)), null), NewSlot.parse("2026-12-09T09:00"))
        assertNull(NewSlot.parse(""))
        assertNull(NewSlot.parse("domani"))
    }

    @Test
    fun anEndBeforeTheStartIsDropped() {
        assertNull(NewSlot.parse("2026-12-09T09:00/2026-12-09T08:00")?.end)
    }

    @Test
    fun previewOfAnEventAcrossMidnightCoversBothDays() {
        val preview =
            GridPreview(LocalDateTime(day, LocalTime(23, 0)), LocalDateTime(LocalDate(2026, 12, 10), LocalTime(1, 0)))
        assertEquals(1380..1440, preview.minutesOn(day))
        assertEquals(0..60, preview.minutesOn(LocalDate(2026, 12, 10)))
        assertNull(preview.minutesOn(LocalDate(2026, 12, 11)))
    }

    private fun event(endHour: Int, endMinute: Int) =
        CalendarEvent(
            id = "e",
            title = "x",
            startDate = day,
            startTime = LocalTime(9, 0),
            endDate = day,
            endTime = LocalTime(endHour, endMinute),
            timeZone = TimeZone.UTC,
        )

    @Test
    fun resizeMovesTheEnd() {
        assertEquals(LocalTime(10, 30), event(10, 0).resizedBy(30).endTime)
        assertEquals(LocalTime(9, 45), event(10, 0).resizedBy(-15).endTime)
    }

    @Test
    fun resizeNeverGoesBelowAQuarterOfAnHour() {
        assertEquals(LocalTime(9, 15), event(10, 0).resizedBy(-300).endTime)
    }

    @Test
    fun resizeAcrossMidnightChangesTheEndDay() {
        val resized = event(23, 30).resizedBy(60)
        assertEquals(LocalDate(2026, 12, 10), resized.endDate)
        assertEquals(LocalTime(0, 30), resized.endTime)
    }
}
