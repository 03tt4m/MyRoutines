package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.rule.RuleContextProvider
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * Real [RuleContextProvider] for the data layer (ADR 0012).
 *
 * - The days that have an event come from the `calendar_event` table (a synchronous query), so
 *   [RuleCondition.CalendarEventOn] can hold for recurrences.
 * - The places come from the Planner's day situation, kept in the asynchronous [KeyValueStore] under
 *   `planner.contexts.<day>`; a snapshot for the current day is collected into [places] so
 *   [RuleCondition.PlaceIs] can hold too. The snapshot is refreshed when the store changes; a day
 *   rollover is picked up on the next collection (documented limitation).
 */
internal class SqlRuleContextProvider(
    private val database: MyRoutinesDatabase,
    private val settings: KeyValueStore,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) : RuleContextProvider {
    @Volatile
    private var places: Set<String> = emptySet()

    init {
        val today = clock.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        CoroutineScope(dispatchers.io + SupervisorJob()).launch {
            settings.observe(contextsKey(today)).collect { raw ->
                places = WorkContext.decodeSet(raw).map { it.name }.toSet()
            }
        }
    }

    override fun places(): Set<String> = places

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

    private fun contextsKey(day: LocalDate) = "planner.contexts.$day"

    private companion object {
        /** How far ahead an event still counts for a series' horizon. */
        const val WINDOW_DAYS = 90
    }
}
