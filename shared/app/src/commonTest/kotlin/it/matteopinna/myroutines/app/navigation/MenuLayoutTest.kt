package it.matteopinna.myroutines.app.navigation

import kotlin.test.Test
import kotlin.test.assertEquals

class MenuLayoutTest {
    private fun MenuLayout.items(group: DestinationGroup) = groups.first { it.group == group }.items

    @Test
    fun everyPageOfTheSidebarIsInTheDefaultMenuOnce() {
        val pages = MenuLayout().destinations
        assertEquals(Destination.entries.filter { it.onDesktop }.toSet(), pages.toSet())
        assertEquals(pages.size, pages.toSet().size)
    }

    @Test
    fun aPageMovesInsideItsHeadingAndThenIntoTheNextOne() {
        val up = MenuLayout().moved(Destination.INBOX, -1)
        assertEquals(
            listOf(Destination.INBOX, Destination.TODAY, Destination.CALENDAR),
            up.items(DestinationGroup.MAIN),
        )
        val across = MenuLayout().moved(Destination.CALENDAR, 1)
        assertEquals(Destination.CALENDAR, across.items(DestinationGroup.PLANNING).first())
        assertEquals(MenuLayout(), MenuLayout().moved(Destination.TODAY, -1))
    }

    @Test
    fun theStoredOrderComesBackAndUnknownNamesAreDropped() {
        val moved = MenuLayout().moved(DestinationGroup.WORK, -1).moved(Destination.TIMER, -1)
        assertEquals(moved, MenuLayout.decode(moved.encode()))
        val partial = MenuLayout.decode("TOOLS:SETTINGS,GONE;NOPE:TODAY")
        assertEquals(DestinationGroup.TOOLS, partial.groups.first().group)
        assertEquals(Destination.SETTINGS, partial.items(DestinationGroup.TOOLS).first())
        assertEquals(MenuLayout().destinations.toSet(), partial.destinations.toSet())
    }
}
