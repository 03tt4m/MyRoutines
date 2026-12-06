package it.matteopinna.myroutines.feature.goals.data

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.database.ledger.LedgerEntry
import it.matteopinna.myroutines.feature.goals.domain.Goal
import it.matteopinna.myroutines.feature.goals.domain.GoalData
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.Levels
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import java.util.Properties
import kotlin.test.assertIs
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

abstract class SqlGoalRepositoryFixture {
    internal val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)

    internal val database = MyRoutinesDatabase(driver)

    internal var counter = 0

    internal val ids = IdGenerator { "id-${++counter}" }

    internal val rome = TimeZone.of("Europe/Rome")

    internal val today = LocalDate(2026, 11, 25)

    internal val clock =
        object : Clock {
            override fun now(): Instant = today.atStartOfDayIn(rome).plus(12.hours)
        }

    internal val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)

    internal val outbox = DeviceIdentityFactory.outbox(database, ids, clock)

    internal val ledger = ActivityLedger(database, outbox, ids, clock)

    internal val repository = SqlGoalRepository(database, GoalSync(database, outbox), ids, clock, dispatchers)

    internal val goal =
        Goal(
            id = "",
            title = "Studiare analisi",
            kind = GoalKind.TIME,
            levels = Levels(300.0, 600.0, 900.0),
            startDate = LocalDate(2026, 11, 1),
            dueDate = LocalDate(2026, 11, 30),
        )

    internal suspend fun create(goal: Goal = this.goal): String =
        assertIs<Outcome.Success<String>>(
            repository.create(goal),
        ).value

    internal suspend fun data(id: String): GoalData = repository.observeAll(rome).first().single { it.goal.id == id }

    internal fun outboxCount(entity: String): Long =
        driver
            .executeQuery(
                null,
                "SELECT count(*) FROM sync_outbox WHERE entity_type = '$entity'",
                { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L) },
                0,
            ).value

    internal fun insertTask(
        id: String,
        projectId: String? = null,
        categoryId: String? = null,
        completedAt: Long? = null,
        title: String = id,
    ) {
        database.taskQueries.insert(
            id,
            null,
            title,
            "",
            if (completedAt == null) "TODO" else "COMPLETED",
            0,
            0,
            null,
            0,
            null,
            null,
            0,
            null,
            1,
            1,
            projectId,
            categoryId,
            "TARGET",
            null,
            null,
        )
        if (completedAt != null) database.taskQueries.updateState("COMPLETED", completedAt, 1, id)
    }

    internal fun log(taskId: String?, day: LocalDate, minutes: Int, routineId: String? = null) {
        val start = day.atStartOfDayIn(rome).plus(9.hours)
        ledger.insert(
            LedgerEntry(
                source = "MANUAL",
                title = "Sessione",
                startedAt = start,
                endedAt = start.plus(minutes.minutes),
                duration = minutes.minutes,
                pause = 0.minutes,
                outcome = "COMPLETED",
                taskId = taskId,
                routineId = routineId,
            ),
        )
    }
}
