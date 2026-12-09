package it.matteopinna.myroutines.sync.calendar

import kotlin.test.Test
import kotlin.test.assertEquals

class PlaceAddressesTest {
    private val addresses = PlaceAddresses(mapOf("università" to "Via Aldo Moro 1, Camerino"))

    @Test
    fun savedPlaceGoesWithItsAddress() {
        assertEquals("Via Aldo Moro 1, Camerino", addresses.resolve(" Università "))
    }

    @Test
    fun handTypedAddressStaysAsWritten() {
        assertEquals("Via Roma 5", addresses.resolve("Via Roma 5"))
    }

    @Test
    fun emptyLocationStaysEmpty() {
        assertEquals("", addresses.resolve(""))
    }
}
