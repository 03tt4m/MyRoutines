package it.matteopinna.myroutines.database

import it.matteopinna.myroutines.core.error.Outcome
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SqlPlaceRepositoryTest : RepositoryFixture() {
    private val places = SqlPlaceRepository(database, outbox, ids, dispatchers, clock)

    private fun place(title: String, id: String = "") = Place(id, title, "", 0, 0, null, 1)

    private suspend fun save(title: String) = assertIs<Outcome.Success<String>>(places.savePlace(place(title))).value

    private fun movement(from: String, to: String, minutes: Long = 15) =
        Movement("", from, to, minutes, 0, 0, null, 1, "CAR")

    @Test
    fun aPlaceIsSavedTrimmedChangedAndQueued() =
        runTest {
            val id = save("  Casa ")
            assertEquals("Casa", places.observePlace(id).first()?.title)

            places.savePlace(place("Ufficio", id))

            assertEquals(listOf("Ufficio"), places.observeAllPlaces().first().map { it.title })
            assertEquals(listOf(id, id), queued("place"))
        }

    @Test
    fun aBlankNameIsRefusedAndASecondPlaceMayShareAName() =
        runTest {
            assertIs<Outcome.Failure>(places.savePlace(place("   ")))
            assertTrue(queued("place").isEmpty())

            save("Casa")
            save("Casa")

            assertEquals(2, places.observeAllPlaces().first().size)
        }

    @Test
    fun aMovementNeedsTwoLivePlacesAndSomeTime() =
        runTest {
            val home = save("Casa")
            val office = save("Ufficio")

            assertIs<Outcome.Failure>(places.saveMovement(movement(home, home)))
            assertIs<Outcome.Failure>(places.saveMovement(movement(home, "missing")))
            assertIs<Outcome.Failure>(places.saveMovement(movement(home, office, minutes = 0)))
            val id = assertIs<Outcome.Success<String>>(places.saveMovement(movement(home, office))).value

            assertEquals(listOf(id), places.observeMovements(fromPlaceId = home).first().map { it.id })
            assertTrue(places.observeMovements(fromPlaceId = office).first().isEmpty())
            assertEquals(listOf(id), queued("movement"))
        }

    @Test
    fun deletingAPlaceHidesItWithItsMovementsAndQueuesBoth() =
        runTest {
            val home = save("Casa")
            val office = save("Ufficio")
            val route = assertIs<Outcome.Success<String>>(places.saveMovement(movement(home, office))).value

            places.deletePlace(home)

            assertNull(places.observePlace(home).first())
            assertNull(places.observeMovement(route).first())
            assertEquals(home, queued("place").last())
            assertEquals(listOf(route, route), queued("movement"))
        }
}
