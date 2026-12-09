package it.matteopinna.myroutines.feature.projects.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.Movement
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.database.placeRepository
import it.matteopinna.myroutines.feature.tasks.data.RepositoryReminderCopier
import it.matteopinna.myroutines.feature.tasks.data.SqlCustomFieldRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlLabelRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlRecurrenceRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlTaskRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlTemplateRepository
import it.matteopinna.myroutines.feature.tasks.data.TaskRecurrences
import it.matteopinna.myroutines.feature.tasks.data.TemplateParts
import it.matteopinna.myroutines.feature.tasks.domain.details
import it.matteopinna.myroutines.notifications.domain.ReminderTarget
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import java.util.Properties
import kotlin.test.assertIs
import kotlin.time.Clock

abstract class TemplatesAndFieldsFixture {
    internal val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)

    internal val database = MyRoutinesDatabase(driver)

    internal var counter = 0

    internal val ids = IdGenerator { "id-${++counter}" }

    internal val clock = Clock.System

    internal val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)

    internal val outbox = DeviceIdentityFactory.outbox(database, ids, clock)

    internal val reminders = MemoryReminders()

    internal val copier = RepositoryReminderCopier(reminders)

    internal val recurrences = TaskRecurrences(database, outbox, ids, clock, SystemZoneProvider)

    internal val tasks =
        SqlTaskRepository(database, outbox, ids, clock, SystemZoneProvider, dispatchers, recurrences, copier)

    internal val events = ProjectEvents(database, outbox, ids)

    internal val details = SqlProjectDetailsRepository(database, outbox, tasks, events, ids, clock, dispatchers)

    internal val projects = SqlProjectRepository(database, outbox, tasks, details, events, ids, clock, dispatchers)

    internal val labels = SqlLabelRepository(database, outbox, tasks, ids, clock, dispatchers)

    internal val fields = SqlCustomFieldRepository(database, outbox, ids, clock, dispatchers)

    internal val series =
        SqlRecurrenceRepository(database, recurrences, tasks, copier, clock, SystemZoneProvider, dispatchers)

    internal val templates =
        SqlTemplateRepository(
            database,
            outbox,
            TemplateParts(tasks, projects, projects, labels, fields, recurrences, reminders, copier),
            ids,
            clock,
            SystemZoneProvider,
            dispatchers,
        )

    internal val today = clock.today(TimeZone.currentSystemDefault())

    internal fun <T> ok(outcome: Outcome<T>): T = assertIs<Outcome.Success<T>>(outcome).value

    internal fun validationField(outcome: Outcome<*>): String? =
        (assertIs<Outcome.Failure>(outcome).error as? AppError.Validation)?.field

    internal fun queued(entity: String): Set<String> =
        database.syncOutboxQueries
            .selectSendable(1_000)
            .executeAsList()
            .filter { it.entity_type == entity }
            .mapTo(mutableSetOf()) { it.entity_id }

    internal fun day(offset: Int): LocalDate = today.plus(offset, DateTimeUnit.DAY)

    internal fun target(taskId: String) = ReminderTarget(ReminderTargetType.TASK, taskId)

    internal val places = placeRepository(database, outbox, ids, dispatchers, clock)

    internal fun newPlace(title: String) = Place("", title, "", 0, 0, null, 0)

    internal suspend fun place(title: String): String = ok(places.savePlace(newPlace(title)))

    internal fun movement(from: String, to: String, minutes: Long) =
        Movement(
            "",
            from,
            to,
            minutes,
            0,
            0,
            null,
            0,
            "CAR",
        )

    internal suspend fun stored(taskId: String) = tasks.observeTask(taskId).first()!!
}
