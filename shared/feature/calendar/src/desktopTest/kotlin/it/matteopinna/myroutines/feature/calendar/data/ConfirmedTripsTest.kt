package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import it.matteopinna.myroutines.feature.calendar.domain.planner.TravelLeg
import it.matteopinna.myroutines.feature.calendar.domain.planner.toTime
import it.matteopinna.myroutines.feature.calendar.domain.planner.withMargin
import it.matteopinna.myroutines.feature.calendar.presentation.planner.InMemorySettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime
import kotlin.test.Test
import kotlin.test.assertEquals

class ConfirmedTripsTest {
    private val day = LocalDate(2026, 12, 12)
    private val places = listOf(place("casa", "Casa"), place("sede", "Sede"))
    private val tasks = mapOf("a" to ConfirmedTask(600, "Sede"))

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

    private suspend fun legs(
        timeline: List<CalendarItem> = emptyList(),
        confirmed: Map<String, ConfirmedTask> = tasks,
        kept: List<IntRange> = emptyList(),
        now: Int = 0,
        minutes: Int? = 20,
    ) = confirmedLegs(Confirmation(day, timeline, confirmed, null, kept, now), places) { _, _ -> minutes }

    @Test
    fun aConfirmedTaskElsewhereGetsItsTripWithTheMargin() =
        runTest {
            assertEquals(listOf(ConfirmedLeg("a", TravelLeg("casa", "sede", 600, withMargin(20)))), legs())
        }

    @Test
    fun noTripWhenItIsNotNeededOrNotKnown() =
        runTest {
            assertEquals(emptyList(), legs(confirmed = mapOf("a" to ConfirmedTask(600, "Casa"))))
            assertEquals(emptyList(), legs(confirmed = mapOf("a" to ConfirmedTask(600, "Altrove"))))
            assertEquals(emptyList(), legs(confirmed = emptyMap()))
            assertEquals(emptyList(), legs(minutes = null))
            assertEquals(emptyList(), legs(now = 600))
            assertEquals(emptyList(), legs(listOf(item("Casa → Sede", 570, 600, ItemType.TRAVEL))))
            assertEquals(emptyList(), legs(listOf(item("Riunione", 500, 560, place = "Sede"))))
        }

    @Test
    fun noTripOverKeptTimeOrAnotherCommitment() =
        runTest {
            assertEquals(emptyList(), legs(kept = listOf(560..590)))
            assertEquals(emptyList(), legs(listOf(item("Chiamata", 580, 600))))
            // What ends when the trip starts is not in its way.
            assertEquals(1, legs(kept = listOf(500..600 - withMargin(20))).size)
        }

    @Test
    fun twoTasksInTheSamePlaceNeedOneTripAndOnlyProposalsAreNotAStop() =
        runTest {
            val both = tasks + ("b" to ConfirmedTask(700, "Sede"))
            assertEquals(listOf("a"), legs(confirmed = both).map { it.taskId })
            val idea = item("Idea", 480, 500, place = "Sede").copy(proposed = true)
            assertEquals(listOf("a"), legs(listOf(idea)).map { it.taskId })
        }

    @Test
    fun theWrittenTripsSurviveAndSkipUnreadableLines() =
        runTest {
            val settings = InMemorySettings()
            val inserted = InsertedTrips(settings)
            val trip = InsertedTrip(day, "a", 600, "sede", "e1")
            inserted.add(listOf(trip))
            val leg = TravelLeg("casa", "sede", 600, 25)

            assertEquals(true, inserted.observe().first().covers(day, leg))
            assertEquals(false, inserted.observe().first().covers(day, leg.copy(arriveMinute = 610)))
            assertEquals(emptyList(), inserted.take(setOf("b")))
            assertEquals(listOf(trip), inserted.take(setOf("a")))
            assertEquals(emptyList(), inserted.observe().first())

            settings.put("planner.inserted_trips", "boh\nieri|a|1|x|y\n2026-12-12|a|tardi|x|y")
            assertEquals(emptyList(), inserted.observe().first())
        }
}
