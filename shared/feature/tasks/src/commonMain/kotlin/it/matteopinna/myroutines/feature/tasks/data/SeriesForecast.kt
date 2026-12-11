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
 * The repetitions from today on that [SeriesGenerator] has not created yet. A series counted from completion
 * has none: its next day is known only once the open one is closed.
 */
internal class SeriesForecast(
    private val database: MyRoutinesDatabase,
    private val clock: Clock,
    private val zones: ZoneProvider,
    private val signals: RuleContextProvider,
    private val dispatchers: AppDispatchers,
) : TaskForecast {
    private val tasks = database.taskQueries

    override fun observe(from: LocalDate, to: LocalDate): Flow<List<ForecastTask>> =
        combine(
            database.taskRecurrenceQueries
                .selectActive()
                .asFlow()
                .mapToList(dispatchers.io),
            // Only to read again when a task or a category changes.
            tasks.selectDated(from = from.toString(), to = to.toString()).asFlow(),
        ) { series, _ -> series.flatMap { forecast(it, from, to) } }
            .flowOn(dispatchers.io)

    private fun forecast(row: Task_recurrence, from: LocalDate, to: LocalDate): List<ForecastTask> {
        val rule = row.toRule()
        if (rule.anchor != RepeatAnchor.SCHEDULE) return emptyList()
        val days = days(row, rule, from, to)
        if (days.isEmpty()) return emptyList()
        val latest = tasks.selectLatestOccurrence(row.id).executeAsOneOrNull() ?: return emptyList()
        val template = SeriesFields.decode(latest.series_base)?.onto(latest) ?: latest
        val planned = template.keepsPlannedDay()
        val color = categoryColor(template.category_id)
        return days.map { day ->
            ForecastTask(
                taskId = latest.id,
                recurrenceId = row.id,
                day = day,
                title = template.title,
                planned = planned,
                minute = template.planned_minute?.toInt().takeIf { planned },
                durationMinutes = (template.estimate_minutes ?: template.estimate_min_minutes)?.toInt(),
                quick = template.size == QUICK,
                hardDeadline = !planned && template.hard_deadline != 0L,
                color = color,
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
        var day = row.next_date?.let(LocalDate::parse)
        var count = row.generated
        val found = mutableListOf<LocalDate>()
        val times = rule.maxCount ?: Int.MAX_VALUE
        while (day != null && day <= to && count < times) {
            val following = rule.nextAfter(day, start)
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

    private companion object {
        const val QUICK = "QUICK"
    }
}
