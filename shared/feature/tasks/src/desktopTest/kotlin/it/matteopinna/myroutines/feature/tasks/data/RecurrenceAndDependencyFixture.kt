package it.matteopinna.myroutines.feature.tasks.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import java.util.Properties
import kotlin.test.assertIs
import kotlin.time.Clock
import kotlin.time.Instant

abstract class RecurrenceAndDependencyFixture {
    internal val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)

    internal val database = MyRoutinesDatabase(driver)

    internal var counter = 0

    internal val ids = IdGenerator { "id-${++counter}" }

    internal val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)

    internal var now: Instant = noonOf(MONDAY)

    internal val clock =
        object : Clock {
            override fun now(): Instant = now
        }

    internal val outbox = DeviceIdentityFactory.outbox(database, ids, clock)

    internal val copiedReminders = mutableListOf<Pair<String, String>>()

    internal val copier = ReminderCopier { from, to -> copiedReminders += from to to }

    internal val recurrences = TaskRecurrences(database, outbox, ids, clock, SystemZoneProvider)

    internal val tasks =
        SqlTaskRepository(database, outbox, ids, clock, SystemZoneProvider, dispatchers, recurrences, copier)

    internal val series =
        SqlRecurrenceRepository(database, recurrences, tasks, copier, clock, SystemZoneProvider, dispatchers)

    internal val dependencies = SqlDependencyRepository(database, outbox, ids, clock, dispatchers)

    internal val overdue = SqlOverdueRepository(database, tasks, clock, dispatchers)

    internal val settings = OverdueSettings(MemoryStore())

    internal val maintenance =
        TaskMaintenance(database, recurrences, tasks, settings, copier, clock, SystemZoneProvider, dispatchers)

    internal suspend fun create(title: String, due: LocalDate? = MONDAY, hard: Boolean = false): String =
        assertIs<Outcome.Success<String>>(
            tasks.create(TaskDetails(title = title, dueDate = due, hardDeadline = hard)),
        ).value

    internal suspend fun open() = tasks.observeTopLevel().first().filter { it.state.isOpen }

    internal class MemoryStore : KeyValueStore {
        private val values = MutableStateFlow(emptyMap<String, String>())

        override fun observe(key: String): Flow<String?> = values.map { it[key] }

        override suspend fun put(key: String, value: String) {
            values.value += key to value
        }
    }

    internal companion object {
        val MONDAY = LocalDate(2026, 11, 23)

        fun noonOf(day: LocalDate): Instant =
            LocalDateTime(
                day,
                LocalTime(12, 0),
            ).toInstant(TimeZone.currentSystemDefault())
    }
}
