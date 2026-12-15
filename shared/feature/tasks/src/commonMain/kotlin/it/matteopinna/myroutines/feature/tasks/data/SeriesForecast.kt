package it.matteopinna.myroutines.feature.tasks.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.rule.RuleContextProvider
import it.matteopinna.myroutines.core.task.ForecastTask
import it.matteopinna.myroutines.core.task.TaskForecast
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.Task_recurrence
import it.matteopinna.myroutines.feature.tasks.domain.MissedOccurrences
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatAnchor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * The repetitions from today on that [SeriesGenerator] has not created yet. For a series counted from completion
 * they assume each one is done on its day.
 */
internal class SeriesForecast(
    private val database: MyRoutinesDatabase,
    private val clock: Clock,
    private val zones: ZoneProvider,
    private val signals: RuleContextProvider,
    private val dispatchers: AppDispatchers,
    private val store: SeriesStore,
) : TaskForecast {
    private val tasks = database.taskQueries

    override fun observe(from: LocalDate, to: LocalDate): Flow<List<ForecastTask>> =
        combine(
            database.taskRecurrenceQueries
                .selectActive()
                .asFlow()
                .mapToList(dispatchers.io),
            // Only to read again when a task or a category changes.
            tasks.selectDated(from = from.toString(), to = to.toString(), today = from.toString()).asFlow(),
        ) { series, _ -> series.flatMap { forecast(it, from, to) } }
            .flowOn(dispatchers.io)

    private fun forecast(row: Task_recurrence, from: LocalDate, to: LocalDate): List<ForecastTask> {
        val rule = row.toRule()
        val days = days(row, rule, from, to)
        if (days.isEmpty()) return emptyList()
        val occurrences = tasks.selectOccurrences(row.id).executeAsList()
        return days.mapNotNull { day ->
            val before = occurrences.lastOrNull { it.occurrence_date.orEmpty() < day.toString() }
            val latest = before ?: occurrences.lastOrNull() ?: return@mapNotNull null
            val template = SeriesFields.decode(latest.series_base)?.onto(latest) ?: latest
            val planned = template.keepsPlannedDay()
            ForecastTask(
                recurrenceId = row.id,
                day = day,
                title = template.title,
                planned = planned,
                minute = template.planned_minute?.toInt().takeIf { planned },
                durationMinutes = (template.estimate_minutes ?: template.estimate_min_minutes)?.toInt(),
                quick = template.size == QUICK,
                hardDeadline = !planned && template.hard_deadline != 0L,
                color = categoryColor(template.category_id),
                hasPlace = template.place_id != null,
            )
        }
    }

    private fun categoryColor(id: String?): Int {
        val category = id?.let { database.labelQueries.selectCategory(it).executeAsOneOrNull() }
        return category?.takeIf { it.deleted_at == null }?.color?.toInt() ?: 0
    }

    /** The same dates, count and condition the generator applies, from its next date on. */
    private fun days(row: Task_recurrence, rule: RecurrenceRule, from: LocalDate, to: LocalDate): List<LocalDate> {
        val today = clock.now().toLocalDateTime(zones.current()).date
        if (to < today) return emptyList()
        val start = LocalDate.parse(row.start_date)
        val existing =
            tasks
                .selectOccurrences(row.id)
                .executeAsList()
                .mapNotNullTo(mutableSetOf()) { it.occurrence_date }
        var day = firstDay(row, rule, today)
        var count = row.generated
        val found = mutableListOf<LocalDate>()
        val times = rule.maxCount ?: Int.MAX_VALUE
        while (day != null && day <= to && count < times) {
            val following = rule.following(day, start)
            // A series that skips missed ones creates only the latest of the days already gone.
            val skipped = rule.missed == MissedOccurrences.SKIP && following != null && following <= today
            val wanted = !skipped && day.toString() !in existing
            if (wanted && rule.conditionHolds(day, clock, zones, signals)) {
                count++
                if (day >= today && day >= from) found += day
            }
            day = following
        }
        return found
    }

    private fun firstDay(row: Task_recurrence, rule: RecurrenceRule, today: LocalDate): LocalDate? {
        val next = row.next_date?.let(LocalDate::parse)
        if (next != null || rule.anchor == RepeatAnchor.SCHEDULE) return next
        // Counted from completion: from the open one still to be done, as if done on its day or today.
        val open = store.openOccurrences(row.id).firstNotNullOfOrNull { it.occurrence_date } ?: return null
        return rule.nextFromCompletion(maxOf(LocalDate.parse(open), today))
    }

    private fun RecurrenceRule.following(day: LocalDate, start: LocalDate): LocalDate? =
        if (anchor == RepeatAnchor.SCHEDULE) nextAfter(day, start) else nextFromCompletion(day)

    private companion object {
        const val QUICK = "QUICK"
    }
}
