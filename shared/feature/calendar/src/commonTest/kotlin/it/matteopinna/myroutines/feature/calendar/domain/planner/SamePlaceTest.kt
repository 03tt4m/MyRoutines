package it.matteopinna.myroutines.feature.calendar.domain.planner

import it.matteopinna.myroutines.core.travel.isSamePlace
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SamePlaceTest {
    private val window = Availability(LocalTime(9, 0), LocalTime(18, 0), capacityPercent = 100, bufferMinutes = 10)
    private val event = 14 * 60..15 * 60
    private val atGym = listOf(PlaceAnchor(event.first, "Via Roma 1, 60035 Jesi AN", event.last))

    private fun task(minutes: Int = 30) =
        Candidate("a", "a", 0, asap = false, null, false, null, minutes, PlanTier.TARGET, inProgress = false)
            .copy(placeTitle = "Palestra", placeAddress = "Via Roma 1")

    private fun start(candidate: Candidate, busy: List<IntRange> = listOf(event)) =
        DayPlanner
            .plan(
                window,
                0,
                busy,
                listOf(PlannerScoring.score(candidate, kotlinx.datetime.LocalDate(2026, 12, 10))),
                atGym,
            ).blocks
            .single()
            .startMinute

    @Test
    fun theAddressWrittenOnTheEventIsThePlace() {
        assertTrue(isSamePlace("Via Roma 1, 60035 Jesi AN", "Palestra", "via roma 1"))
        assertTrue(isSamePlace("Palestra, Via Verdi", "palestra", ""))
        assertFalse(isSamePlace("Via Verdi 2", "Palestra", "Via Roma 1"))
        assertEquals(event.first - 10 - 30, start(task()))
    }

    @Test
    fun aCloseTaskLeavesTheTimeOfTheTrip() {
        val near =
            task().copy(
                placeTitle = "Posta",
                placeAddress = "",
                nearbyPlaces =
                    listOf(
                        PlaceSpot("Palestra", "Via Roma 1", minutes = 12),
                    ),
            )

        assertEquals(event.first - withMargin(12) - 30, start(near))
    }

    @Test
    fun withNoRoomBeforeItGoesRightAfter() {
        val busyBefore = listOf(9 * 60..13 * 60 + 50, event)

        assertEquals(event.last + 10, start(task(), busyBefore))
    }
}
