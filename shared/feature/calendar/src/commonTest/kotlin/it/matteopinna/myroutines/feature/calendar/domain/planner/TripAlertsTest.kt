package it.matteopinna.myroutines.feature.calendar.domain.planner

import kotlin.test.Test
import kotlin.test.assertEquals

class TripAlertsTest {
    private val twenty: (String, String) -> Int? = { _, _ -> 20 }
    private val needed = withMargin(20)

    private fun at(title: String, start: Int, end: Int, place: String? = null) = DayEntry(title, start, end, place)

    private fun trip(title: String, start: Int, end: Int) = DayEntry(title, start, end, isTrip = true)

    @Test
    fun saysWhenTheGapIsShorterThanTheTrip() {
        val entries = listOf(at("Corso", 600, 660, "a"), at("Turno", 670, 730, "b"))

        val alerts = TripAlerts.of(entries, startPlaceId = null, fromMinute = 0, minutes = twenty)

        assertEquals(listOf(TripAlert.NoTime("Corso", "Turno", needed, 10)), alerts)
    }

    @Test
    fun enoughTimeSamePlaceOrUnknownTimeSayNothing() {
        val roomy = listOf(at("Corso", 600, 660, "a"), at("Turno", 660 + needed, 760, "b"))
        val same = listOf(at("Corso", 600, 660, "a"), at("Turno", 660, 730, "a"))
        val tight = listOf(at("Corso", 600, 660, "a"), at("Turno", 660, 730, "b"))

        assertEquals(emptyList(), TripAlerts.of(roomy, null, 0, twenty))
        assertEquals(emptyList(), TripAlerts.of(same, null, 0, twenty))
        assertEquals(emptyList(), TripAlerts.of(tight, null, 0) { _, _ -> null })
    }

    @Test
    fun saysWhenSomethingWithoutPlaceTakesTheWayThere() {
        val entries = listOf(at("Telefonata", 590, 610), at("Turno", 610, 700, "b"))

        val alerts = TripAlerts.of(entries, startPlaceId = "a", fromMinute = 0, minutes = twenty)

        assertEquals(listOf(TripAlert.OverWay("Telefonata", "Turno")), alerts)
    }

    @Test
    fun aTripInTheCalendarIsReportedOnceWithItsName() {
        val entries =
            listOf(
                at("Test", 670, 715, "a"),
                trip("CRI → Casa", 705, 720),
                at("Pranzo", 720, 780, "b"),
            )

        val alerts = TripAlerts.of(entries, null, 0, twenty)

        assertEquals(listOf(TripAlert.OverTrip("Test", "CRI → Casa")), alerts)
    }

    @Test
    fun whatIsAlreadyPastIsLeftAlone() {
        val entries = listOf(at("Corso", 600, 660, "a"), at("Turno", 670, 730, "b"), trip("Vecchio", 600, 620))

        assertEquals(emptyList(), TripAlerts.of(entries, null, fromMinute = 800, minutes = twenty))
    }
}
