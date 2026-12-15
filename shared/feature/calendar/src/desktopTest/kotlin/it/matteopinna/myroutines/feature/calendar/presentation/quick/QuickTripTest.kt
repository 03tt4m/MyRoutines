package it.matteopinna.myroutines.feature.calendar.presentation.quick

import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** A trip set freely on the quick card: "torna a casa" or "vai a X". */
class QuickTripTest {
    private val day = LocalDate(2026, 12, 15)
    private val trip =
        QuickDraft(QuickType.TRIP, "", day, minute = 19 * 60, minutes = 25, place = "Casa", from = "Palestra")

    private fun item(title: String, from: Int, to: Int, place: String) =
        CalendarItem(
            key = title,
            ref = ItemRef.Event(title, day),
            type = ItemType.EVENT,
            title = title,
            start = LocalDateTime(day, LocalTime(from, 0)),
            end = LocalDateTime(day, LocalTime(to, 0)),
            allDay = false,
            location = place,
        )

    @Test
    fun aTripIsSavedAsATravelNamedAfterItsPlaces() {
        val created = trip.toEvent(TimeZone.UTC)

        assertEquals(EventKind.TRAVEL, created.kind)
        assertEquals("Palestra → Casa", created.title)
        assertEquals("Casa", created.location)
        assertEquals(LocalTime(19, 25), created.endTime)
    }

    @Test
    fun aTripOpensAgainWithBothItsPlaces() {
        val reopened = trip.toEvent(TimeZone.UTC).copy(id = "t").toDraft(null)

        assertEquals(QuickType.TRIP, reopened.type)
        assertEquals("Palestra", reopened.from)
        assertEquals("Casa", reopened.place)
    }

    @Test
    fun aTripNeedsItsTwoPlacesButNoName() {
        assertTrue(trip.canSave())
        assertFalse(trip.copy(from = "").canSave())
        assertFalse(trip.copy(place = " ").canSave())
    }

    @Test
    fun aTripLeavesFromWhereTheLastThingEnded() {
        val items = listOf(item("Lavoro", 9, 17, "Ufficio"), item("Palestra", 18, 19, "Palestra"))

        assertEquals("Palestra", placeAt(items, trip))
        assertEquals("Ufficio", placeAt(items, trip.copy(minute = 17 * 60 + 30)))
        assertNull(placeAt(items, trip.copy(minute = 8 * 60)))
    }

    @Test
    fun onlySomethingWithAPlaceAndATimeOffersATripAfter() {
        val gym = QuickDraft(QuickType.EVENT, "Palestra", day, minute = 18 * 60, minutes = 60, place = "Palestra")

        assertTrue(gym.canLeaveFrom())
        assertEquals(LocalDateTime(day, LocalTime(19, 0)), gym.endsAt())
        assertFalse(gym.copy(place = "").canLeaveFrom())
        assertFalse(trip.canLeaveFrom())
    }
}
