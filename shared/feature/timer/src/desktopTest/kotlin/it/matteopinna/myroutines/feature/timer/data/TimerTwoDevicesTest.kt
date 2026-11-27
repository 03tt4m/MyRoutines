package it.matteopinna.myroutines.feature.timer.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.database.sync.RemoteChange
import it.matteopinna.myroutines.feature.timer.domain.FocusMode
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset
import it.matteopinna.myroutines.feature.timer.domain.TimerRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Two devices with their own database, exchanging rows the way the sync engine does (ADR 0009). */
class TimerTwoDevicesTest {
    private class SharedClock(
        var current: Instant,
    ) : Clock {
        override fun now(): Instant = current
    }

    private val clock = SharedClock(Instant.fromEpochMilliseconds(1_800_000_000_000))
    private val start = clock.current
    private val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)

    private inner class Device(
        name: String,
    ) {
        private var counter = 0
        private val ids = IdGenerator { "$name-${++counter}" }
        private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
        private val database = MyRoutinesDatabase(driver)
        private val outbox = DeviceIdentityFactory.outbox(database, ids, clock)
        private val ledger = LedgerWriter(ActivityLedger(database, outbox, ids, clock))
        val presets = SqlPresetRepository(database, outbox, ids, clock, dispatchers)
        val timer = SqlTimerRepository(database, outbox, ledger, presets, ids, clock, dispatchers)
        private val activities = SqlActivityRepository(database, outbox, ledger, ids, clock, dispatchers)
        val rows =
            DeviceIdentityFactory.syncRows(
                database,
                driver,
                ids,
                clock,
                dispatchers,
                reconcilers = listOf(TimerReconciler(database, timer)),
            )

        suspend fun entries() = activities.observeBetween(start - 1.days, start + 1.days).first()

        suspend fun conflicts() = rows.observeConflicts().first()

        suspend fun start(request: TimerRequest): String = assertIs<Outcome.Success<String>>(timer.start(request)).value
    }

    private fun advance(by: Duration) {
        clock.current += by
    }

    /** Each device uploads its queue and the other downloads it, both ways, until nothing is left to send. */
    private fun sync(a: Device, b: Device) {
        repeat(MAX_ROUNDS) {
            if (send(a, b) + send(b, a) == 0) return
        }
    }

    private fun send(from: Device, to: Device): Int {
        val batch = from.rows.pending(BATCH)
        if (batch.rows.isEmpty()) return 0
        to.rows.apply(batch.rows.map { RemoteChange(it, from.rows.deviceId()) })
        from.rows.markSent(batch.outboxIds)
        return batch.rows.size
    }

    private fun stopwatch(title: String) = TimerRequest(TimerKind.STOPWATCH, title, null, null)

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

    private companion object {
        const val MAX_ROUNDS = 4
        const val BATCH = 500L
    }
}
