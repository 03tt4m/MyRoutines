package it.matteopinna.myroutines.app.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BackStackTest {
    @Test
    fun startsOnTodayWithNoBack() {
        val stack = BackStack()
        assertEquals(Destination.TODAY, stack.current)
        assertFalse(stack.canGoBack)
        assertFalse(stack.goBack())
    }

    @Test
    fun backReturnsToPreviousSection() {
        val stack = BackStack()
        stack.navigate(Destination.INBOX)
        stack.navigate(Destination.TASKS)
        assertTrue(stack.goBack())
        assertEquals(Destination.INBOX, stack.current)
        assertTrue(stack.goBack())
        assertEquals(Destination.TODAY, stack.current)
        assertFalse(stack.canGoBack)
    }

    @Test
    fun revisitingASectionMovesItOnTop() {
        val stack = BackStack()
        stack.navigate(Destination.INBOX)
        stack.navigate(Destination.TASKS)
        stack.navigate(Destination.INBOX)
        stack.goBack()
        assertEquals(Destination.TASKS, stack.current)
        stack.goBack()
        assertEquals(Destination.TODAY, stack.current)
    }

    @Test
    fun goingToTodayClearsHistory() {
        val stack = BackStack()
        stack.navigate(Destination.INBOX)
        stack.navigate(Destination.TODAY)
        assertEquals(Destination.TODAY, stack.current)
        assertFalse(stack.canGoBack)
    }

    @Test
    fun menuThenSettingsGoesBackToMenu() {
        val stack = BackStack()
        stack.navigate(Destination.MENU)
        stack.navigate(Destination.SETTINGS)
        stack.goBack()
        assertEquals(Destination.MENU, stack.current)
    }

    @Test
    fun customStartIsTheRootAndBackLeavesFromIt() {
        val stack = BackStack(start = Destination.PLANNER)
        assertEquals(Destination.PLANNER, stack.current)
        stack.navigate(Destination.TODAY)
        assertTrue(stack.goBack())
        assertEquals(Destination.PLANNER, stack.current)
        assertFalse(stack.goBack())
    }

    @Test
    fun navigatingToCustomStartClearsHistory() {
        val stack = BackStack(start = Destination.PLANNER)
        stack.navigate(Destination.TASKS)
        stack.navigate(Destination.PLANNER)
        assertFalse(stack.canGoBack)
    }
}
