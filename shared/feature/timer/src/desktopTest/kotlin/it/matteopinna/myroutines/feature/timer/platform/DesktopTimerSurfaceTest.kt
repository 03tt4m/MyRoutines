package it.matteopinna.myroutines.feature.timer.platform

import it.matteopinna.myroutines.core.lock.LockScreenPrivacy
import it.matteopinna.myroutines.feature.timer.data.SqlTimerRepositoryFixture
import it.matteopinna.myroutines.feature.timer.domain.SoundProfile
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerRequest
import it.matteopinna.myroutines.feature.timer.domain.TimerSoundPlayer
import it.matteopinna.myroutines.feature.timer.domain.TimerVolume
import it.matteopinna.myroutines.feature.timer.presentation.MemoryStore
import it.matteopinna.myroutines.notifications.data.NotificationCenter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** The alert of a timer on Windows, when the timer closes at the very moment it rings (E-A8-2, E-A8-3). */
@OptIn(ExperimentalCoroutinesApi::class)
class DesktopTimerSurfaceTest : SqlTimerRepositoryFixture() {
    private var played = 0

    private val player =
        object : TimerSoundPlayer {
            override suspend fun hasCustom() = false

            override suspend fun import(bytes: ByteArray) = false

            override suspend fun removeCustom() = Unit

            override suspend fun play(profile: SoundProfile, volumePercent: Int) {
                played++
            }
        }

    private fun surface(scope: CoroutineScope) =
        DesktopTimerSurface(
            clock,
            NotificationCenter(database, ids, clock, dispatchers),
            LockScreenPrivacy { false },
            player,
            TimerVolume(MemoryStore()),
            outbox,
            timer,
            scope,
        )

    private suspend fun TestScope.pass(time: Duration) {
        clock.advance(time)
        advanceTimeBy(time)
    }

    private suspend fun countdown(): String = startTimer(TimerRequest(TimerKind.COUNTDOWN, "Pasta", null, 1.minutes))

    @Test
    fun aTimerThatEndsByItselfAlertsEvenWhenItClosesAtThatMoment() =
        runTest {
            val surface = surface(backgroundScope)
            countdown()
            surface.show(timer.observeActive().first())
            runCurrent()

            pass(1.minutes)
            timer.settle(clock.current)
            surface.show(timer.observeActive().first())
            runCurrent()

            assertEquals(1, played)
        }

    @Test
    fun theBackupSoundsOnlyWhenTheOtherDeviceDidNot() =
        runTest {
            val surface = surface(backgroundScope)
            val silent = countdown()
            database.timerSessionQueries.setRinger("telefono", 0, silent)
            surface.show(timer.observeActive().first())
            runCurrent()
            pass(1.minutes)
            timer.settle(clock.current)
            // The other device sounded, and the sync brought that here.
            timer.markAlerted(silent, clock.current)
            surface.show(timer.observeActive().first())
            pass(31.seconds)
            runCurrent()
            assertEquals(0, played)

            val alone = countdown()
            database.timerSessionQueries.setRinger("telefono", 0, alone)
            surface.show(timer.observeActive().first())
            runCurrent()
            pass(1.minutes)
            timer.settle(clock.current)
            surface.show(timer.observeActive().first())
            pass(31.seconds)
            runCurrent()
            assertEquals(1, played)
        }
}
