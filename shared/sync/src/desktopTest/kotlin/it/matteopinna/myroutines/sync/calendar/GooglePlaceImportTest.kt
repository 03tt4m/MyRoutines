package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.travel.PlaceSearch
import it.matteopinna.myroutines.core.travel.PlaceSearchResult
import it.matteopinna.myroutines.database.Place
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GooglePlaceImportTest : GooglePlaceImportFixture() {
    @Test
    fun aFoundLocationBecomesAPlaceWithItsAddressAndIsAskedOnce() =
        runTest {
            event("Palestra Atlas, Via Roma 1")
            event("palestra atlas,  via roma 1")

            import.run()
            import.run()

            assertEquals(1, asked.size)
            assertEquals(
                listOf("Palestra Atlas" to "Via Roma, 1, 60035 Jesi (AN), Italia"),
                saved().map { it.title to it.address },
            )
            assertEquals(mapOf("palestra atlas, via roma 1" to "Palestra Atlas"), titles())
        }

    @Test
    fun aPlaceAlreadySavedAtThatAddressIsReused() =
        runTest {
            places.savePlace(Place("", "Allenamento", "Via Roma 1, 60035 Jesi AN", 0, 0, null, 0))
            event("Via Roma, 1 - Jesi")

            import.run()

            assertEquals(1, saved().size)
            assertEquals(mapOf("via roma, 1 - jesi" to "Allenamento"), titles())
        }

    @Test
    fun whatIsAlreadyAPlaceIsPastOrIsALinkIsNotAsked() =
        runTest {
            places.savePlace(Place("", "Casa", "Via Verdi 2", 0, 0, null, 0))
            calendar("busy", "BUSY")
            event("Casa")
            event("Via Verdi 2, Ancona")
            event("https://meet.google.com/abc")
            event("Via Roma 1", end = NOW - 1)
            event("Via Roma 1", calendar = "busy")
            event("")

            import.run()

            assertTrue(asked.isEmpty())
            assertEquals(1, saved().size)
        }

    @Test
    fun anAddressNotFoundWaitsToBeWrittenByHandWithoutAPlace() =
        runTest {
            hits = emptyList()
            event("Sala riunioni 2")

            import.run()
            import.run()

            assertEquals(1, asked.size)
            assertTrue(saved().isEmpty())
            assertEquals(listOf("Sala riunioni 2"), waiting())

            aliases.ignore("Sala riunioni 2")
            assertTrue(waiting().isEmpty())
        }

    @Test
    fun aWaitingLocationLeavesTheListOnceWrittenByHand() =
        runTest {
            hits = emptyList()
            event("Dal dentista")
            import.run()

            val added = places.savePlace(Place("", "Dentista", "Via Po 3", 0, 0, null, 0))
            aliases.remember("Dal dentista", (added as Outcome.Success).value)

            assertTrue(waiting().isEmpty())
            assertEquals("Dentista", titles()["dal dentista"])
        }

    @Test
    fun aRefusalStopsAndIsTriedAgainOnlyLater() =
        runTest {
            failure = PlaceSearchResult.Refused
            event("Via Roma 1")
            event("Via Verdi 2")

            import.run()
            import.run()

            assertEquals(1, asked.size)
            assertTrue(waiting().isEmpty())

            failure = null
            clock.millis += 7 * HOUR
            event("Via Roma 1, Jesi", end = clock.millis + HOUR)
            import.run()

            assertEquals("Via Roma 1, Jesi", asked.last())
        }

    @Test
    fun noMoreThanTheDailyLimitIsAsked() =
        runTest {
            hits = emptyList()
            repeat(DAILY_PLACE_SEARCHES + 5) { event("Posto numero $it") }

            import.run()
            import.run()

            assertEquals(DAILY_PLACE_SEARCHES, asked.size)
        }
}
