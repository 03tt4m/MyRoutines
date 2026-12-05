package it.matteopinna.myroutines.notifications.engine

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.notifications.data.NotificationCenter
import it.matteopinna.myroutines.notifications.data.NotificationPayloads
import it.matteopinna.myroutines.notifications.data.ReminderSettings
import it.matteopinna.myroutines.notifications.data.SqlQuietHoursRepository
import it.matteopinna.myroutines.notifications.data.SqlReminderRepository
import it.matteopinna.myroutines.notifications.domain.OverdueTask
import it.matteopinna.myroutines.notifications.domain.ReminderTarget
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import kotlinx.coroutines.Dispatchers
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import java.util.Properties
import kotlin.time.Instant

abstract class ReminderEngineFixture {
    internal val zone = TimeZone.of("Europe/Rome")

    internal val day = LocalDate(2026, 11, 27)

    internal val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)

    internal val database = MyRoutinesDatabase(driver)

    internal var counter = 0

    internal val ids = IdGenerator { "id-${++counter}" }

    internal val clock = FakeClock(at(8, 0))

    internal val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)

    internal val payloads = NotificationPayloads(DeviceIdentityFactory.outbox(database, ids, clock))

    internal val reminders = SqlReminderRepository(database, payloads, ids, clock, dispatchers)

    internal val quiet = SqlQuietHoursRepository(database, payloads, ids, clock, dispatchers)

    internal val center = NotificationCenter(database, ids, clock, dispatchers)

    internal val settings = ReminderSettings(MemoryStore())

    internal val events = FakeEvents(zone, day)

    internal var late = listOf<OverdueTask>()

    internal val engine =
        ReminderEngine(
            database,
            reminders,
            listOf(events),
            center,
            quiet,
            settings,
            clock,
            { zone },
            dispatchers,
            overdue = { late },
        )

    internal val target = ReminderTarget(ReminderTargetType.EVENT, "e1")

    internal fun at(hour: Int, minute: Int = 0): Instant = LocalDateTime(day, LocalTime(hour, minute)).toInstant(zone)
}
