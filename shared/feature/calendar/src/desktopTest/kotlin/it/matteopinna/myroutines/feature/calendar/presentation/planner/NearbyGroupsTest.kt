package it.matteopinna.myroutines.feature.calendar.presentation.planner

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.travel.TravelMode
import it.matteopinna.myroutines.core.travel.TravelResult
import it.matteopinna.myroutines.core.travel.TravelTimes
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.database.TravelBook
import it.matteopinna.myroutines.database.placeRepository
import it.matteopinna.myroutines.feature.calendar.domain.planner.Candidate
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlanTier
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

private class CountingTimes : TravelTimes {
    var asked = 0

    override fun hasKey() = true

    override fun setKey(key: String) = Unit

    override suspend fun between(from: String, to: String, mode: TravelMode): TravelResult {
        asked++
        return TravelResult.Found(10, from, to)
    }
}

class NearbyGroupsTest : PlannerViewModelFixture() {
    private val places = placeRepository(database, outbox, ids, dispatchers, clock)
    private val times = CountingTimes()
    private val book = TravelBook(places, times)

    private suspend fun place(title: String): Place {
        val saved = places.savePlace(Place("", title, "Via $title", 0, 0, null, 1))
        return places.observePlace((saved as Outcome.Success<String>).value).first()!!
    }

    private fun task(id: String, place: Place) =
        Candidate(id, id, 0, false, null, false, plannedDate = null, 30, PlanTier.TARGET, inProgress = false)
            .copy(placeId = place.id)

    @Test
    fun aMissingRouteIsAskedOnceAndThenKept() =
        runTest {
            val here = place("Sede")
            val gym = place("Palestra")
            val byId = listOf(here, gym).associateBy { it.id }
            val tasks = listOf(task("a", gym))

            val first = nearbyGroups(book, byId, tasks, listOf(here.id), null)
            val again = nearbyGroups(book, byId, tasks, listOf(here.id), null)

            assertEquals(listOf("a"), first.single().second.map { it.candidate.id })
            assertEquals(first, again)
            assertEquals(1, times.asked)
        }

    @Test
    fun aPassAsksNoMoreThanItsBudget() =
        runTest {
            val here = place("Sede")
            val others = (1..5).map { place("Posto $it") }
            val byId = (others + here).associateBy { it.id }

            nearbyGroups(book, byId, others.map { task(it.title, it) }, listOf(here.id), null, lookups = 2)

            assertEquals(2, times.asked)
        }
}
