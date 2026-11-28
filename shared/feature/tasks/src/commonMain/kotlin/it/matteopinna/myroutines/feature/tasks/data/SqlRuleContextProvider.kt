package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.rule.RuleContextProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * Real [RuleContextProvider] for the data layer (ADR 0012). The days that have an event come from the
 * `calendar_event` table (a synchronous query), so [RuleCondition.CalendarEventOn] can hold for recurrences.
 * Places are not available here — the Planner keeps them in an asynchronous [it.matteopinna.myroutines.core.storage.KeyValueStore]
 * — so [places] stays empty until a snapshot is wired; place conditions simply never hold in the data layer.
 */
internal class SqlRuleContextProvider(
    private val database: MyRoutinesDatabase,
    private val clock: Clock,
) : RuleContextProvider {
    override fun calendarDays(): Set<LocalDate> {
        val today = clock.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        val from = today.minus(1, DateTimeUnit.DAY).toString()
        val to = today.plus(WINDOW_DAYS, DateTimeUnit.DAY).toString()
        return database.calendarEventQueries
            .selectInRange(from = from, to = to)
            .executeAsList()
            .mapNotNull { runCatching { LocalDate.parse(it.start_date) }.getOrNull() }
            .toSet()
    }

    private companion object {
        /** How far ahead an event still counts for a series' horizon. */
        const val WINDOW_DAYS = 90
    }
}
