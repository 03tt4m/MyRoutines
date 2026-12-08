package it.matteopinna.myroutines.feature.timer.platform

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

class PendingAlarmTest {
    private val now = Instant.fromEpochMilliseconds(1_000_000)

    @Test
    fun anAlarmStillToComeIsCancelledOrReplaced() {
        val future = PendingAlarm(now + 1.milliseconds, slot = 1)

        assertEquals(1, PendingAlarm.slotToCancel(future, now))
        assertEquals(1, PendingAlarm.slotForNext(future, now))
    }

    @Test
    fun anAlarmWhoseTimeHasComeIsLeftToRing() {
        listOf(PendingAlarm(now, slot = 0), PendingAlarm(now - 1.milliseconds, slot = 0)).forEach { due ->
            assertNull(PendingAlarm.slotToCancel(due, now))
            assertEquals(1, PendingAlarm.slotForNext(due, now))
        }
        assertEquals(0, PendingAlarm.slotForNext(PendingAlarm(now, slot = 1), now))
    }

    @Test
    fun withoutAKnownAlarmTheFirstSlotIsUsed() {
        assertEquals(0, PendingAlarm.slotToCancel(null, now))
        assertEquals(0, PendingAlarm.slotForNext(null, now))
    }
}
