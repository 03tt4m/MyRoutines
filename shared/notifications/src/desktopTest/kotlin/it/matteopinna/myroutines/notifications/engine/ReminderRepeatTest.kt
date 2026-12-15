package it.matteopinna.myroutines.notifications.engine

import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderRepeat
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Repetition and escalation of reminders (ADR 0023). */
class ReminderRepeatTest : ReminderEngineFixture() {
    private val insisting = ReminderSpec(ReminderAnchor.START, 15, repeat = ReminderRepeat(5, 2, escalate = true))

    private suspend fun arrange() {
        reminders.replace(target, listOf(insisting))
        engine.tick()
    }

    @Test
    fun anUnansweredReminderRingsAgainAndTheLastRingIsImportant() =
        runTest {
            arrange()
            clock.current = at(9, 45)
            assertEquals(
                false,
                engine
                    .tick()
                    .delivered
                    .single()
                    .important,
            )

            clock.current = at(9, 50)
            val second = engine.tick()
            assertEquals(false, second.delivered.single().important)
            assertEquals(at(9, 55), second.nextAt)

            clock.current = at(9, 55)
            assertEquals(
                true,
                engine
                    .tick()
                    .delivered
                    .single()
                    .important,
            )
            clock.current = at(10, 30)
            assertTrue(engine.tick().delivered.isEmpty())
        }

    @Test
    fun answeringOneRingStopsTheOthers() =
        runTest {
            arrange()
            clock.current = at(9, 45)
            val first = engine.tick().delivered.single()

            center.markRead(first.id)

            clock.current = at(9, 55)
            assertTrue(engine.tick().delivered.isEmpty())
        }

    @Test
    fun ringsMissedWhileOffArriveOnce() =
        runTest {
            arrange()
            clock.current = at(10, 30)

            assertEquals(1, engine.tick().delivered.size)
            assertEquals(1, center.observeRecent().first().size)
        }

    @Test
    fun anItemThatIsGoneStopsRinging() =
        runTest {
            arrange()
            clock.current = at(9, 45)
            engine.tick()
            events.exists = false

            clock.current = at(9, 50)
            assertTrue(engine.tick().delivered.isEmpty())
        }

    @Test
    fun theRepetitionIsStoredWithinItsLimits() =
        runTest {
            reminders.replace(target, listOf(insisting.copy(repeat = ReminderRepeat(1, 99))))

            assertEquals(
                ReminderRepeat(5, 10),
                reminders
                    .observe(target)
                    .first()
                    .single()
                    .repeat,
            )
        }
}
