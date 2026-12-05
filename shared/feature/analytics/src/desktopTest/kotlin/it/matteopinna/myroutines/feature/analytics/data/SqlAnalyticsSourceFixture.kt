@file:Suppress("ktlint:standard:max-line-length")

package it.matteopinna.myroutines.feature.analytics.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.analytics.domain.Period
import it.matteopinna.myroutines.feature.analytics.domain.PeriodKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import java.util.Properties

abstract class SqlAnalyticsSourceFixture {
    internal val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)

    internal val database = MyRoutinesDatabase(driver)

    internal val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)

    internal val source = SqlAnalyticsSource(database, dispatchers)

    internal val zone = TimeZone.UTC

    internal val week = Period.of(PeriodKind.WEEK, LocalDate(2026, 11, 26))

    internal val minute = 60_000L

    internal fun at(day: Int, hour: Int, minuteOfHour: Int = 0): Long =
        LocalDate(2026, 11, day).atStartOfDayIn(zone).toEpochMilliseconds() + (hour * 60L + minuteOfHour) * minute

    internal fun sql(statement: String) = driver.execute(null, statement, 0)

    internal fun entry(
        id: String,
        source: String,
        taskId: String?,
        startedAt: Long,
        minutes: Int,
        interruptions: Int = 0,
    ) {
        database.activityEntryQueries.insert(
            id,
            source,
            "Sessione $id",
            taskId,
            null,
            startedAt,
            startedAt + minutes * minute,
            minutes * minute,
            0,
            "COMPLETED",
            "",
            "dev",
            startedAt,
            startedAt,
            interruptions.toLong(),
            null,
            null,
        )
    }

    internal fun seed() {
        database.labelQueries.insertCategory("c1", "Studio", 2, 0, 0, 0)
        database.projectQueries.insert("p1", "Tesi", "", "", "ACTIVE", 0, null, null, "c1", 4, 0, 0, 0)
        sql(
            "INSERT INTO task(id, title, state, project_id, created_at, updated_at, completed_at, estimate_minutes) VALUES ('t1', 'Capitolo 1', 'COMPLETED', 'p1', 0, 0, ${at(
                24,
                18,
            )}, 60)",
        )
        sql(
            "INSERT INTO task(id, title, state, category_id, created_at, updated_at) VALUES ('t2', 'Libero', 'OPEN', 'c1', 0, 0)",
        )
        entry("a1", "TIMER", "t1", at(23, 9), 60, interruptions = 2)
        entry("a2", "MANUAL", "t2", at(24, 10), 30)
        entry("a3", "TIMER", null, at(30, 9), 45) // outside the week
        sql("UPDATE activity_entry SET deleted_at = 1 WHERE id = 'zzz'")
    }

    internal suspend fun data() = source.observe(week, zone).first()
}
