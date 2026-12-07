package it.matteopinna.myroutines.core.lock

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class AppLockControllerTest {
    private var now = Instant.parse("2026-12-07T23:59:30Z")
    private val controller =
        AppLockController(
            object : Clock {
                override fun now() = now
            },
        ).apply { delay = 1.minutes }

    private fun away(duration: Duration) {
        controller.left()
        now += duration
        controller.returned()
    }

    @Test
    fun startsLocked() = assertFalse(controller.unlocked.value)

    @Test
    fun shortAbsenceAcrossMidnightStaysUnlocked() {
        controller.unlock()
        away(59.seconds)
        assertTrue(controller.unlocked.value)
    }

    @Test
    fun absenceAsLongAsTheDelayLocks() {
        controller.unlock()
        away(1.minutes)
        assertFalse(controller.unlocked.value)
    }

    @Test
    fun leavingTwiceCountsFromTheFirstTime() {
        controller.unlock()
        controller.left()
        now += 40.seconds
        away(30.seconds)
        assertFalse(controller.unlocked.value)
    }

    @Test
    fun clockMovedBackLocks() {
        controller.unlock()
        away((-5).minutes)
        assertFalse(controller.unlocked.value)
    }

    @Test
    fun expiryIsSeenWhileStillAway() {
        controller.unlock()
        controller.left()
        now += 2.minutes
        controller.lockIfExpired()
        assertFalse(controller.unlocked.value)
    }

    @Test
    fun returningWithoutLeavingChangesNothing() {
        controller.unlock()
        now += 10.minutes
        controller.returned()
        assertTrue(controller.unlocked.value)
    }
}
