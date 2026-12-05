package it.matteopinna.myroutines.feature.timer.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.feature.timer.domain.FocusMode
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset
import it.matteopinna.myroutines.feature.timer.domain.TimerRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import java.util.Properties
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

abstract class SqlTimerRepositoryFixture {
    internal val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)

    internal val database = MyRoutinesDatabase(driver)

    internal var counter = 0

    internal val ids = IdGenerator { "id-${++counter}" }

    internal val clock = FakeClock(Instant.fromEpochMilliseconds(1_800_000_000_000))

    internal val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)

    internal val outbox = DeviceIdentityFactory.outbox(database, ids, clock)

    internal val ledger = LedgerWriter(ActivityLedger(database, outbox, ids, clock))

    internal val presets = SqlPresetRepository(database, outbox, ids, clock, dispatchers)

    internal val timer = SqlTimerRepository(database, outbox, ledger, presets, ids, clock, dispatchers)

    internal val activities = SqlActivityRepository(database, outbox, ledger, ids, clock, dispatchers)

    internal val start = clock.current

    internal suspend fun dayEntries() = activities.observeBetween(start - 1.days, start + 1.days).first()

    internal suspend fun startTimer(request: TimerRequest): String =
        assertIs<Outcome.Success<String>>(
            timer.start(request),
        ).value

    internal suspend fun autoPreset(autoBreak: Boolean, autoWork: Boolean): TimerPreset {
        val id =
            assertIs<Outcome.Success<String>>(
                presets.save(TimerPreset("", "Prova", FocusMode.CUSTOM, 25, 5, 15, 4, autoBreak, autoWork)),
            ).value
        return presets.get(id)
    }

    internal fun pomodoro(preset: TimerPreset) =
        TimerRequest(
            kind = TimerKind.POMODORO_WORK,
            title = "Tesi",
            taskId = null,
            target = preset.settings.work,
            seriesId = "series",
            cycle = 1,
            presetId = preset.id,
            autoEnd = preset.autoStartBreak,
        )
}
