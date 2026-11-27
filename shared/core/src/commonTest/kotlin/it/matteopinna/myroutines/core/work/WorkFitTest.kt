package it.matteopinna.myroutines.core.work

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WorkFitTest {
    @Test
    fun contextSetRoundTripsInSpecOrder() {
        val set = setOf(WorkContext.PHONE, WorkContext.HOME)
        val encoded = WorkContext.encodeSet(set)
        assertEquals("HOME,PHONE", encoded)
        assertEquals(set, WorkContext.decodeSet(encoded))
    }

    @Test
    fun unknownOrMissingValuesAreIgnored() {
        assertEquals(setOf(WorkContext.GYM), WorkContext.decodeSet("GYM, SPACE,"))
        assertEquals(emptySet(), WorkContext.decodeSet(null))
        assertNull(WorkContext.fromStorage("SPACE"))
        assertNull(Energy.fromStorage(null))
        assertEquals(Energy.HIGH, Energy.fromStorage("HIGH"))
    }
}
