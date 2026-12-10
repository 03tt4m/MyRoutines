package it.matteopinna.myroutines.database

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.travel.TravelMode
import it.matteopinna.myroutines.core.travel.TravelResult
import it.matteopinna.myroutines.core.travel.TravelTimes
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

private class FakeTimes : TravelTimes {
    val asked = mutableListOf<Triple<String, String, TravelMode>>()
    var key = true
    var answer: TravelResult = TravelResult.Found(10, "a", "b")

    override fun hasKey() = key

    override fun setKey(key: String) = Unit

    override suspend fun between(from: String, to: String, mode: TravelMode): TravelResult {
        asked += Triple(from, to, mode)
        return answer
    }
}

class TravelBookTest : RepositoryFixture() {
    private val places = SqlPlaceRepository(database, outbox, ids, dispatchers, clock)
    private val times = FakeTimes()
    private val book = TravelBook(places, times)

    private suspend fun place(title: String, address: String = "Via $title", id: String = ""): Place {
        val saved = places.savePlace(Place(id, title, address, 0, 0, null, 1))
        return places.observePlace(assertIs<Outcome.Success<String>>(saved).value).first()!!
    }

    private suspend fun kept() = places.observeMovements().first()

    @Test
    fun aRouteIsAskedOnceAndOnlyWhenNeeded() =
        runTest {
            val home = place("Casa")
            val office = place("Ufficio")
            place("Palestra")

            book.refresh(home.id)
            assertEquals(0, times.asked.size)

            assertEquals(10, book.minutes(home, office))
            assertEquals(10, book.minutes(home, office))
            assertEquals(1, times.asked.size)
        }

    @Test
    fun theKnownTimeNeverAsksTheService() =
        runTest {
            assertNull(book.knownMinutes(place("Casa"), place("Ufficio")))
            assertEquals(0, times.asked.size)
        }

    @Test
    fun aNewAddressDropsCarTimesAndAsksAgainOnlyTheChosenModes() =
        runTest {
            val home = place("Casa")
            val office = place("Ufficio")
            val gym = place("Palestra")
            book.minutes(home, office)
            book.switchMode(home, gym, TravelMode.BIKE)
            times.asked.clear()

            val moved = place("Casa", "Via Nuova", home.id)
            book.refresh(moved.id)

            assertEquals(listOf(Triple("Via Nuova", "Via Palestra", TravelMode.BIKE)), times.asked)
            assertEquals(listOf("BIKE"), kept().map { it.mode })
        }

    @Test
    fun tripsTypedByHandAndTimesWithoutAnAddressStay() =
        runTest {
            val home = place("Casa")
            val office = place("Ufficio")
            places.saveMovement(Movement("", home.id, office.id, 90, 0, 0, null, 1, "TRAIN"))
            places.saveMovement(Movement("", office.id, home.id, 20, 0, 0, null, 1, "CAR"))

            place("Casa", "", home.id)
            book.refresh(home.id)
            assertEquals(2, kept().size)

            place("Casa", "Via Nuova", home.id)
            times.key = false
            book.refresh(home.id)
            assertEquals(2, kept().size)

            times.key = true
            book.refresh(home.id)
            assertEquals(listOf("TRAIN"), kept().map { it.mode })
        }

    @Test
    fun anAddressNotFoundIsNotAskedAgainButANetworkErrorIs() =
        runTest {
            val home = place("Casa")
            val office = place("Ufficio")
            times.answer = TravelResult.Unavailable
            book.minutes(home, office)
            book.minutes(home, office)
            assertEquals(2, times.asked.size)

            times.answer = TravelResult.AddressNotFound
            book.minutes(home, office)
            book.minutes(home, office)
            assertEquals(3, times.asked.size)
        }
}
