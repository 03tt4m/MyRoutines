package it.matteopinna.myroutines.feature.calendar.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The trips to and from a commitment follow it when it moves or changes length. */
class TripLinksTest {
    private val day = LocalDate(2026, 12, 15)

    private fun at(hour: Int, minute: Int = 0) = LocalDateTime(day, LocalTime(hour, minute))

    private fun trip(id: String, title: String, from: LocalTime, to: LocalTime) =
        CalendarEvent(
            id = id,
            title = title,
            startDate = day,
            startTime = from,
            endTime = to,
            kind = EventKind.TRAVEL,
            timeZone = TimeZone.UTC,
            location = title.substringAfter(TRIP_ARROW),
        )

    private val going = trip("going", "Casa → Palestra", LocalTime(17, 30), LocalTime(17, 55))
    private val back = trip("back", "Palestra → Casa", LocalTime(19, 0), LocalTime(19, 25))
    private val other = trip("other", "Ufficio → Casa", LocalTime(19, 0), LocalTime(19, 30))
    private val gym = TimeSlot(at(18), at(19))

    @Test
    fun movingTheCommitmentMovesTheTripThereAndTheOneBack() {
        val moved = followedTrips(listOf(going, back, other), "Palestra", gym, TimeSlot(at(19), at(20)))

        assertEquals(listOf("going", "back"), moved.map { it.first.id })
        assertEquals(LocalTime(18, 30), moved[0].second.startTime)
        assertEquals(LocalTime(20, 25), moved[1].second.endTime)
    }

    @Test
    fun endingLaterMovesOnlyTheTripBack() {
        val moved = followedTrips(listOf(going, back), "Palestra", gym, TimeSlot(at(18), at(20)))

        assertEquals(listOf("back"), moved.map { it.first.id })
        assertEquals(LocalTime(20, 0), moved.single().second.startTime)
    }

    @Test
    fun aTripFarFromTheCommitmentOrWithoutAPlaceStays() {
        val far = trip("far", "Casa → Palestra", LocalTime(16, 0), LocalTime(16, 30))

        assertTrue(followedTrips(listOf(far), "Palestra", gym, TimeSlot(at(19), at(20))).isEmpty())
        assertTrue(followedTrips(listOf(going), "", gym, TimeSlot(at(19), at(20))).isEmpty())
    }
}
