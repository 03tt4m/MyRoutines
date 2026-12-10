package it.matteopinna.myroutines.feature.tasks.presentation.places

import kotlin.test.Test
import kotlin.test.assertEquals

class PostalAddressTest {
    @Test
    fun anAddressTypedBeforeOpensInTheThreeBoxes() {
        assertEquals(
            PostalAddress("Via Gallodoro", "84", "60035 Jesi"),
            PostalAddress.parse("Via Gallodoro, 84,60035 Jesi"),
        )
        assertEquals(PostalAddress("Via Roma", town = "60035 Jesi"), PostalAddress.parse("Via Roma, 60035 Jesi"))
        assertEquals(PostalAddress("Via Roma", "8/A"), PostalAddress.parse("Via Roma, 8/A"))
        assertEquals(PostalAddress(town = "60035 Jesi"), PostalAddress.parse("60035 Jesi"))
        assertEquals(PostalAddress(), PostalAddress.parse(""))
    }

    @Test
    fun theBoxesAreJoinedWithoutEmptyPieces() {
        assertEquals("Via Romagna, 24, Monte San Vito", PostalAddress(" Via Romagna ", "24", "Monte San Vito").joined())
        assertEquals("Via Roma, Jesi", PostalAddress("Via Roma", "", "Jesi").joined())
    }
}
