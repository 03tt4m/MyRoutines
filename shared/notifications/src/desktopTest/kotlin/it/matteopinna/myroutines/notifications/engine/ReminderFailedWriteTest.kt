package it.matteopinna.myroutines.notifications.engine

import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/** A pass whose notifications could not be stored must not use up the reminders it was about to ring. */
class ReminderFailedWriteTest : ReminderEngineFixture() {
    @Test
    fun aFailedWriteLeavesTheReminderDueAndAsksForARetry() =
        runTest {
            reminders.replace(target, listOf(ReminderSpec(ReminderAnchor.START, 15)))
            engine.tick()
            clock.current = at(9, 46)
            driver.execute(
                null,
                "CREATE TRIGGER refuse BEFORE INSERT ON notification_entry BEGIN SELECT RAISE(ABORT, 'disk full'); END",
                0,
            )

            val failed = engine.tick()

            assertTrue(failed.delivered.isEmpty())
            assertEquals(clock.current + 5.minutes, failed.nextAt)

            driver.execute(null, "DROP TRIGGER refuse", 0)
            clock.current = at(9, 47)
            assertEquals(listOf("Dentista"), engine.tick().delivered.map { it.title })
        }
}
