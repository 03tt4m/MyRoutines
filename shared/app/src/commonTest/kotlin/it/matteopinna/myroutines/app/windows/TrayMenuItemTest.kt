package it.matteopinna.myroutines.app.windows

import kotlin.test.Test
import kotlin.test.assertEquals

class TrayMenuItemTest {
    @Test
    fun withNothingStoredEveryEntryShows() {
        assertEquals(TrayMenuItem.entries.toSet(), TrayMenuItem.decode(null))
    }

    @Test
    fun theChoiceSurvivesBeingStored() {
        val chosen = setOf(TrayMenuItem.TIMER, TrayMenuItem.MINI_TODAY)

        assertEquals(chosen, TrayMenuItem.decode(TrayMenuItem.encode(chosen)))
        assertEquals(emptySet(), TrayMenuItem.decode(TrayMenuItem.encode(emptySet())))
    }

    @Test
    fun unknownNamesAreDropped() {
        assertEquals(setOf(TrayMenuItem.TODAY), TrayMenuItem.decode("TODAY,SOMETHING_NEW,"))
    }
}
