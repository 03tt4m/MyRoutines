package it.matteopinna.myroutines.designsystem.component

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SelectAllTargetTest {
    @Test
    fun onlyTheRegisteredScreenAnswers() {
        val target = SelectAllTarget()
        assertFalse(target.selectAll())
        var count = 0
        val first = { count += 1 }
        val second = { count += 10 }
        target.register(first)
        target.register(second)
        target.unregister(first)
        assertTrue(target.selectAll())
        assertEquals(10, count)
        target.unregister(second)
        assertFalse(target.selectAll())
    }
}
