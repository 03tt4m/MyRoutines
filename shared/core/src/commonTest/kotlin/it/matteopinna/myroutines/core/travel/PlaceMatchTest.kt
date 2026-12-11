package it.matteopinna.myroutines.core.travel

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlaceMatchTest {
    private val gym = PlaceHit("Palestra Atlas", "Via Roma", "1", "60035", "Jesi", "AN", "Italia")
    private val other = gym.copy(street = "Corso Matteotti", town = "Ancona")

    @Test
    fun keysIgnoreSpacingCapitalsPunctuationAndCountry() {
        assertEquals("via roma 1", placeKey("  Via   Roma 1 "))
        assertEquals(addressKey("Via Roma, 1, 60035 Jesi (AN), Italia"), addressKey("via roma 1 60035 jesi AN"))
    }

    @Test
    fun linksAndTooShortTextsAreNotPlaces() {
        assertFalse(canBePlace(""))
        assertFalse(canBePlace("  A "))
        assertFalse(canBePlace("https://meet.google.com/abc"))
        assertFalse(canBePlace("www.example.org"))
        assertTrue(canBePlace("Duomo"))
    }

    @Test
    fun theStreetWrittenSaysWhichResult() {
        assertEquals(gym, surePlace("Via Roma 1, Jesi", listOf(gym)))
        assertEquals(other, surePlace("Corso Matteotti 1", listOf(gym, other)))
    }

    @Test
    fun theSameStreetInTwoTownsNeedsTheTown() {
        val twin = gym.copy(town = "Ancona")
        assertNull(surePlace("Via Roma 1", listOf(gym, twin)))
        assertEquals(twin, surePlace("Via Roma 1, Ancona", listOf(gym, twin)))
    }

    @Test
    fun aBusinessWithMoreSeatsNeedsTheTown() {
        assertEquals(gym, surePlace("Palestra Atlas", listOf(gym)))
        assertNull(surePlace("Palestra Atlas", listOf(gym, other)))
        assertEquals(other, surePlace("Palestra Atlas, Ancona", listOf(gym, other)))
    }

    @Test
    fun unrelatedOrIncompleteResultsAreNotTaken() {
        assertNull(surePlace("Sala riunioni 2", listOf(gym)))
        assertNull(surePlace("Jesi", listOf(gym.copy(name = "Jesi", street = ""))))
        assertNull(surePlace("Via Roma 1", emptyList()))
        // Only common words: nothing says it is that street.
        assertNull(surePlace("via", listOf(gym)))
    }

    @Test
    fun theTitleIsTheBusinessNameOnlyWhenTheTextStartsWithIt() {
        assertEquals("Palestra Atlas", placeTitle("Palestra Atlas, Via Roma 1", gym))
        assertEquals("Via Roma 1, Jesi", placeTitle(" Via Roma 1, Jesi ", gym.copy(name = "Via Roma, 1")))
        assertEquals("Atlas in centro", placeTitle("Atlas in centro", gym))
    }
}
