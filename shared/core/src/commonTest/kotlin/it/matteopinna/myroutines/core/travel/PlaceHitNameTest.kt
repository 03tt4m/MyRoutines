package it.matteopinna.myroutines.core.travel

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlaceHitNameTest {
    private fun hit(name: String, street: String) = PlaceHit(name, street, "1", "60035", "Jesi")

    @Test
    fun aBusinessKeepsTheNameGoogleMapsGivesIt() {
        assertEquals("Palestra Fitness", hit("Palestra Fitness", "Via Roma").businessName())
    }

    @Test
    fun aPlainAddressHasNoName() {
        assertNull(hit("Via Roma 1", "Via Roma").businessName())
        assertNull(hit("", "Via Roma").businessName())
    }

    @Test
    fun aNameWithoutStreetIsStillTheName() {
        assertEquals("Stazione", hit(" Stazione ", "").businessName())
    }
}
