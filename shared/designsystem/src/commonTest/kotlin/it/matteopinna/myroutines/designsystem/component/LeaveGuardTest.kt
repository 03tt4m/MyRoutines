package it.matteopinna.myroutines.designsystem.component

import kotlin.test.Test
import kotlin.test.assertEquals

class LeaveGuardTest {
    private val log = mutableListOf<String>()
    private val guard = LeaveGuard()

    @Test
    fun movesAtOnceWithoutAForm() {
        guard.leave { log += "moved" }
        assertEquals(listOf("moved"), log)
    }

    @Test
    fun asksTheFormOpenedLastUntilItIsClosed() {
        guard.register { proceed ->
            log += "first"
            proceed()
        }
        val withdraw = guard.register { log += "second" }
        guard.leave { log += "moved" }
        withdraw()
        guard.leave { log += "moved" }
        assertEquals(listOf("second", "first", "moved"), log)
    }
}
