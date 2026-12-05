package it.matteopinna.myroutines.feature.timer.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.database.sync.RemoteChange
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import java.util.Properties
import kotlin.test.assertIs
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/** Two devices with their own database, exchanging rows the way the sync engine does (ADR 0009). */
abstract class TimerTwoDevicesFixture {
    internal class SharedClock(
        var current: Instant,
    ) : Clock {
        override fun now(): Instant = current
    }

    internal val clock = SharedClock(Instant.fromEpochMilliseconds(1_800_000_000_000))

    internal val start = clock.current

    internal val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)

    internal inner class Device(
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

    internal fun advance(by: Duration) {
        clock.current += by
    }

    /** Each device uploads its queue and the other downloads it, both ways, until nothing is left to send. */
    internal fun sync(a: Device, b: Device) {
        repeat(MAX_ROUNDS) {
            if (send(a, b) + send(b, a) == 0) return
        }
    }

    internal fun send(from: Device, to: Device): Int {
        val batch = from.rows.pending(BATCH)
        if (batch.rows.isEmpty()) return 0
        to.rows.apply(batch.rows.map { RemoteChange(it, from.rows.deviceId()) })
        from.rows.markSent(batch.outboxIds)
        return batch.rows.size
    }

    internal fun stopwatch(title: String) = TimerRequest(TimerKind.STOPWATCH, title, null, null)

    internal companion object {
        const val MAX_ROUNDS = 4
        const val BATCH = 500L
    }
}
