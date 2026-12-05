package it.matteopinna.myroutines.feature.timer.data

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.feature.timer.domain.FocusMode
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset
import it.matteopinna.myroutines.feature.timer.domain.TimerRequest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

class TimerTwoDevicesTest : TimerTwoDevicesFixture() {
    @Test
    fun bothDevicesEndingTheSameSessionLogItOnceAtTheFirstEnd() =
        runTest {
            val phone = Device("phone")
            val pc = Device("pc")
            val id = phone.start(stopwatch("Studio"))
            sync(phone, pc)
            advance(10.minutes)
            phone.timer.finish(id)
            advance(1.minutes)
            pc.timer.finish(id)
            sync(phone, pc)

            for (device in listOf(phone, pc)) {
                val entry = device.entries().single()
                assertEquals(10.minutes, entry.duration)
                assertEquals(start + 10.minutes, entry.endedAt)
                assertNull(device.timer.observeActive().first())
            }
        }

    @Test
    fun aPauseAfterAnotherDeviceEndedDoesNotReopenTheSession() =
        runTest {
            val phone = Device("phone")
            val pc = Device("pc")
            val id = phone.start(stopwatch("Codice"))
            sync(phone, pc)
            advance(5.minutes)
            phone.timer.finish(id)
            advance(2.minutes)
            pc.timer.pause(id)
            sync(phone, pc)

            for (device in listOf(phone, pc)) {
                assertNull(device.timer.observeActive().first())
                assertEquals(5.minutes, device.entries().single().duration)
            }
        }

    @Test
    fun aPomodoroReachingItsTargetOnBothDevicesStartsOneBreak() =
        runTest {
            val phone = Device("phone")
            val pc = Device("pc")
            val presetId =
                assertIs<Outcome.Success<String>>(
                    phone.presets.save(TimerPreset("", "Prova", FocusMode.CUSTOM, 25, 5, 15, 4, true, false)),
                ).value
            sync(phone, pc)
            phone.start(
                TimerRequest(
                    kind = TimerKind.POMODORO_WORK,
                    title = "Tesi",
                    taskId = null,
                    target = 25.minutes,
                    seriesId = "series",
                    cycle = 1,
                    presetId = presetId,
                    autoEnd = true,
                ),
            )
            sync(phone, pc)
            advance(26.minutes)
            phone.timer.settle(clock.now())
            pc.timer.settle(clock.now())
            sync(phone, pc)

            val breaks = listOf(phone, pc).map { it.timer.observeActive().first()!! }
            assertEquals(TimerKind.POMODORO_BREAK, breaks[0].kind)
            assertEquals(breaks[0].id, breaks[1].id)
            for (device in listOf(phone, pc)) {
                assertEquals(25.minutes, device.entries().single().duration)
                assertTrue(
                    device.timer
                        .observeOthers()
                        .first()
                        .isEmpty(),
                )
                assertTrue(device.conflicts().isEmpty(), "No versions put aside for an automatic transition")
            }
        }

    @Test
    fun offlineStartsOnTwoDevicesLeaveTheOlderOneToTheUser() =
        runTest {
            val phone = Device("phone")
            val pc = Device("pc")
            val older = phone.start(stopwatch("Lettura"))
            advance(1.minutes)
            pc.start(stopwatch("Email"))
            advance(10.minutes)
            sync(phone, pc)

            for (device in listOf(phone, pc)) {
                assertEquals(
                    "Email",
                    device.timer
                        .observeActive()
                        .first()!!
                        .title,
                )
                assertEquals(
                    listOf(older),
                    device.timer
                        .observeOthers()
                        .first()
                        .map { it.id },
                )
                assertTrue(device.entries().isEmpty(), "Nothing is logged until the user decides")
            }

            // Stopped at its last command, the start: no time is invented for it.
            val other =
                pc.timer
                    .observeOthers()
                    .first()
                    .single()
            pc.timer.finishAt(older, other.lastEventAt)
            sync(phone, pc)
            for (device in listOf(phone, pc)) {
                assertTrue(
                    device.timer
                        .observeOthers()
                        .first()
                        .isEmpty(),
                )
                assertTrue(device.entries().isEmpty())
            }
        }
}
