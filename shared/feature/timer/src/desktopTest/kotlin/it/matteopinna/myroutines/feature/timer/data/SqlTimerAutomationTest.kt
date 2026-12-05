package it.matteopinna.myroutines.feature.timer.data

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.feature.timer.domain.InterruptionCategory
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerRequest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

class SqlTimerAutomationTest : SqlTimerRepositoryFixture() {
    @Test
    fun automaticNextWorkStartsOnlyWhenNoticedInTime() =
        runTest {
            val preset = autoPreset(autoBreak = true, autoWork = true)
            startTimer(pomodoro(preset))
            // Noticed right away: work, break and next work chain without gaps.
            clock.advance(31.minutes)
            timer.settle(clock.now())
            val next = timer.observeActive().first()!!
            assertEquals(TimerKind.POMODORO_WORK, next.kind)
            assertEquals(start + 30.minutes, next.startedAt)
            assertEquals(2, next.cycle)

            // Noticed hours later: the break ends but no work is invented.
            clock.advance(180.minutes)
            timer.settle(clock.now())
            assertNull(timer.observeActive().first())
            assertEquals(2, dayEntries().size)
        }

    @Test
    fun interruptionsAreCountedInTheLedger() =
        runTest {
            val id = startTimer(TimerRequest(TimerKind.STOPWATCH, "Studio", null, null))
            clock.advance(10.minutes)
            timer.pause(id)
            timer.markInterruption(id, InterruptionCategory.PHONE, null)
            // Changing the answer during the same pause edits the same interruption.
            timer.markInterruption(id, InterruptionCategory.PEOPLE, null)
            clock.advance(2.minutes)
            timer.resume(id)
            clock.advance(5.minutes)
            timer.pause(id)
            timer.markInterruption(id, InterruptionCategory.NOTIFICATIONS, null)
            timer.resume(id)

            val active = timer.observeActive().first()!!
            assertEquals(
                listOf(InterruptionCategory.PEOPLE, InterruptionCategory.NOTIFICATIONS),
                active.interruptions.map { it.category },
            )
            assertTrue(active.interruptions.all { it.endedAt != null })

            timer.updateNotes(id, "capitolo 2")
            timer.finish(id)
            val entry = dayEntries().single()
            assertEquals(2, entry.interruptions)
            assertEquals("capitolo 2", entry.notes)
        }

    @Test
    fun forgottenTimerEndsAtTheChosenTime() =
        runTest {
            val id = startTimer(TimerRequest(TimerKind.STOPWATCH, "Lettura", null, null))
            clock.advance(300.minutes)
            assertTrue(timer.observeActive().first()!!.looksForgotten(clock.now()))

            val tooEarly = timer.finishAt(id, start - 1.minutes)
            assertIs<Outcome.Failure>(tooEarly)
            val inFuture = timer.finishAt(id, clock.now() + 1.minutes)
            assertIs<Outcome.Failure>(inFuture)

            val activityId = assertIs<Outcome.Success<String?>>(timer.finishAt(id, start + 45.minutes)).value
            val entry = dayEntries().single()
            assertEquals(activityId, entry.id)
            assertEquals(45.minutes, entry.duration)
        }

    @Test
    fun shortSessionsDoNotLookForgotten() =
        runTest {
            startTimer(TimerRequest(TimerKind.STOPWATCH, "Codice", null, null))
            clock.advance(180.minutes)
            assertEquals(false, timer.observeActive().first()!!.looksForgotten(clock.now()))
        }
}
