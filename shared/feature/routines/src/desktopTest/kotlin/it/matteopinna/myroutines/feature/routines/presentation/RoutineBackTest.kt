package it.matteopinna.myroutines.feature.routines.presentation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RoutineBackTest {
    @Test
    fun backFromTheHistoryReturnsToTheRoutine() {
        assertEquals("edit:abc", backFrom("history:abc"))
    }

    @Test
    fun backFromAPastRunReturnsToTheHistory() {
        assertEquals("history:abc", backFrom("past:abc|run1"))
    }

    @Test
    fun backFromTheEditorOrARunReturnsToTheList() {
        assertNull(backFrom("edit:abc"))
        assertNull(backFrom("edit:"))
        assertNull(backFrom("run:abc"))
    }
}
