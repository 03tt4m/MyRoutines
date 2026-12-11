package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.database.Movement
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import it.matteopinna.myroutines.feature.calendar.domain.planner.toTime
import it.matteopinna.myroutines.feature.calendar.domain.planner.withMargin
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime
import kotlin.test.Test
import kotlin.test.assertEquals

class PlannerTripsTest {
    private val day = LocalDate(2026, 12, 12)
    private val trips =
        PlannerTrips(
            places = listOf(place("casa", "Casa"), place("sede", "Sede")),
            movements = listOf(Movement("m", "casa", "sede", 20, 0, 0, null, 1, "CAR")),
        )

    private fun place(id: String, title: String) = Place(id, title, "", 0, 0, null, 1)

    private fun item(title: String, start: Int, end: Int, type: ItemType = ItemType.EVENT, place: String = "") =
        CalendarItem(
            key = title,
            ref = ItemRef.Event(title, day),
            type = type,
            title = title,
            start = day.atTime(start.toTime()),
            end = day.atTime(end.toTime()),
            allDay = false,
            location = place,
        )

    @Test
    fun leavesTheTripAndItsMarginBeforeTheStart() {
        val items = listOf(item("Turno", 600, 700, place = "Sede"))

        val departure = trips.departuresOf(day, items, null, emptyMap()).single()

        assertEquals(600 - withMargin(20), departure.leaveMinute)
        assertEquals("Sede", departure.place)
    }

    @Test
    fun aTripInTheCalendarSaysWhenToLeave() {
        val items =
            listOf(
                item("Casa → Sede", 540, 600, ItemType.TRAVEL),
                item("Turno", 600, 700, place = "Sede"),
            )

        assertEquals(540, trips.departuresOf(day, items, null, emptyMap()).single().leaveMinute)
    }

    @Test
    fun nothingToLeaveForWhenAlreadyThereOrOnlyProposed() {
        val here = listOf(item("Pranzo", 600, 700, place = "Casa"))
        val proposed = listOf(item("Idea", 600, 700, place = "Sede").copy(proposed = true))

        assertEquals(emptyList(), trips.departuresOf(day, here, null, emptyMap()))
        assertEquals(emptyList(), trips.departuresOf(day, proposed, null, emptyMap()))
    }
}
