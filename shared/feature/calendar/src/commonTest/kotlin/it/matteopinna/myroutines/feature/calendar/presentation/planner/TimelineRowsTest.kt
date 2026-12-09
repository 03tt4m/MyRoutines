package it.matteopinna.myroutines.feature.calendar.presentation.planner

import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class TimelineRowsTest {
    private val day = LocalDate(2026, 12, 9)

    private fun item(title: String, from: Int, to: Int, allDay: Boolean = false) =
        CalendarItem(
            key = title,
            ref = ItemRef.Task(title),
            type = ItemType.PLANNED_TASK,
            title = title,
            start = LocalDateTime(day, LocalTime(from / 60, from % 60)),
            end = LocalDateTime(day, LocalTime(to / 60, to % 60)),
            allDay = allDay,
        )

    private fun shape(rows: List<TimelineRow>) =
        rows.map {
            when (it) {
                is TimelineRow.AllDay -> "tutto"
                is TimelineRow.Entry -> it.item.title
                is TimelineRow.Blocked -> "blocco:${it.name}"
                is TimelineRow.Free -> "libero ${it.start}-${it.end}"
                is TimelineRow.Now -> "ora"
            }
        }

    @Test
    fun gapsFallBetweenThingsAndKeptFreeTimesAndTheNowMarkerSitsInOrder() {
        val lunch = 12 * 60..14 * 60
        val rows =
            timelineRows(
                day = day,
                items =
                    listOf(
                        item("Tutto", 0, 0, allDay = true),
                        item("A", 9 * 60, 10 * 60),
                        item("B", 14 * 60, 15 * 60),
                    ),
                blocked = listOf(lunch),
                names = mapOf(lunch to "Pausa pranzo"),
                from = 8 * 60,
                until = 18 * 60,
                nowMinute = 9 * 60 + 30,
            )

        assertEquals(
            listOf(
                "tutto",
                "libero 480-540",
                "A",
                "ora",
                "libero 600-720",
                "blocco:Pausa pranzo",
                "B",
                "libero 900-1080",
            ),
            shape(rows),
        )
    }

    @Test
    fun gapsShorterThanAQuarterOfAnHourAreLeftOut() {
        val rows =
            timelineRows(
                day,
                listOf(item("A", 8 * 60, 8 * 60 + 50), item("B", 9 * 60, 10 * 60)),
                emptyList(),
                emptyMap(),
                8 * 60,
                10 * 60,
                null,
            )
        assertEquals(listOf("A", "B"), shape(rows))
    }
}
