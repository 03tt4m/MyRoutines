package it.matteopinna.myroutines.feature.tasks.presentation.places

import kotlin.test.Test
import kotlin.test.assertEquals

class PostalAddressTest {
    @Test
    fun anAddressTypedBeforeOpensInTheRightBoxes() {
        assertEquals(
            PostalAddress("Via Gallodoro", "84", "60035", "Jesi"),
            PostalAddress.parse("Via Gallodoro, 84,60035 Jesi"),
        )
        assertEquals(
            PostalAddress("Via Mamiani", "88", "60125", "Ancona", "AN"),
            PostalAddress.parse("Via Mamiani, 88, 60125 Ancona AN"),
        )
        assertEquals(
            PostalAddress("Via Roma", postcode = "60035", town = "Jesi"),
            PostalAddress.parse("Via Roma, 60035 Jesi"),
        )
        assertEquals(PostalAddress("Via Roma", "8/A"), PostalAddress.parse("Via Roma, 8/A"))
        assertEquals(PostalAddress(postcode = "60035", town = "Jesi"), PostalAddress.parse("60035 Jesi"))
        assertEquals(PostalAddress(), PostalAddress.parse(""))
    }

    @Test
    fun whatIsSavedOpensTheSame() {
        val full = PostalAddress("Via Romagna", "24", "60037", "Monte San Vito", "AN", "Italia")
        assertEquals("Via Romagna, 24, 60037 Monte San Vito (AN), Italia", full.joined())
        assertEquals(full, PostalAddress.parse(full.joined()))
        assertEquals("Via Roma, Jesi", PostalAddress(" Via Roma ", town = "Jesi").joined())
    }
}
