package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.rule.RuleNodeCodec
import it.matteopinna.myroutines.database.Task_recurrence
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatAnchor
import kotlinx.datetime.LocalDate
import it.matteopinna.myroutines.database.Task as TaskRow

/** Starts a series on a task, or changes the rule of the one it belongs to. */
internal class SeriesRules(
    private val ids: IdGenerator,
    private val store: SeriesStore,
) {
    private val series = store.series
    private val tasks = store.tasks

    /** Writes the rule and returns the id of the series. */
    fun write(task: TaskRow, rule: RecurrenceRule, today: LocalDate): String {
        val start = task.occurrence_date?.let(LocalDate::parse) ?: anchorDay(task, today)
        val existing = task.recurrence_id?.let { series.selectById(it).executeAsOneOrNull() }
        val id =
            if (existing == null || existing.deleted_at != null) {
                create(task, rule, start)
            } else {
                change(existing, rule, start, today)
                existing.id
            }
        store.recordSeries(id)
        return id
    }

    private fun create(task: TaskRow, rule: RecurrenceRule, start: LocalDate): String {
        val now = store.now()
        val id = ids.newId()
        series.insert(
            id = id,
            frequency = rule.frequency.name,
            interval = rule.interval.toLong(),
            days = rule.storedDays(),
            anchor = rule.anchor.name,
            start_date = start.toString(),
            next_date = firstNext(rule, start, start)?.toString(),
            until_date = rule.until?.toString(),
            max_count = rule.maxCount?.toLong(),
            generated = 1,
            horizon_days = rule.horizonDays.toLong(),
            missed = rule.missed.name,
            keep_days = rule.keepDays?.toLong(),
            created_at = now,
            updated_at = now,
            condition = RuleNodeCodec.encode(rule.condition),
        )
        // A task without dates gets its first occurrence as deadline: the series needs a day to repeat from.
        val due = task.due_date ?: if (task.planned_date == null) start.toString() else null
        tasks.setRecurrence(
            recurrenceId = id,
            occurrenceDate = start.toString(),
            dueDate = due,
            updatedAt = now,
            id = task.id,
        )
        store.record(task.id)
        return id
    }

    private fun change(row: Task_recurrence, rule: RecurrenceRule, edited: LocalDate, today: LocalDate) {
        val now = store.now()
        val moved = !rule.hasSameDates(row.toRule())
        if (moved) dropAfter(row, maxOf(edited, today), now)
        // The rule is re-aligned to the latest occurrence left, so a new schedule never goes back in time.
        val latest = store.latestDate(row.id, upTo = maxOf(edited, today)) ?: edited
        val nextDate = if (moved) firstNext(rule, latest, maxOf(latest, today))?.toString() else row.next_date
        series.updateRule(
            frequency = rule.frequency.name,
            interval = rule.interval.toLong(),
            days = rule.storedDays(),
            anchor = rule.anchor.name,
            startDate = if (moved) latest.toString() else row.start_date,
            nextDate = nextDate,
            untilDate = rule.until?.toString(),
            maxCount = rule.maxCount?.toLong(),
            horizonDays = rule.horizonDays.toLong(),
            missed = rule.missed.name,
            keepDays = rule.keepDays?.toLong(),
            condition = RuleNodeCodec.encode(rule.condition),
            updatedAt = now,
            id = row.id,
        )
        series.setEnded(endedAt = null, updatedAt = now, id = row.id)
    }

    /** Takes back the open occurrences planned for after [day]: the new schedule creates its own. */
    private fun dropAfter(row: Task_recurrence, day: LocalDate, now: Long) {
        val later = store.openOccurrences(row.id).filter { it.occurrence_date.orEmpty() > day.toString() }
        if (later.isEmpty()) return
        store.delete(later, now)
        series.advance(nextDate = row.next_date, generated = row.generated - later.size, updatedAt = now, id = row.id)
    }

    private fun RecurrenceRule.hasSameDates(other: RecurrenceRule): Boolean =
        copy(horizonDays = 0, missed = other.missed, keepDays = other.keepDays) == other.copy(horizonDays = 0)

    /** The day a new series repeats from. Without dates it is today, or the start when that is later. */
    private fun anchorDay(task: TaskRow, today: LocalDate): LocalDate =
        (task.due_date ?: task.planned_date)?.let(LocalDate::parse)
            ?: task.start_date?.let(LocalDate::parse)?.let { maxOf(it, today) }
            ?: today

    /** Series counted from completion wait for the first one to be closed. */
    private fun firstNext(rule: RecurrenceRule, start: LocalDate, after: LocalDate): LocalDate? =
        if (rule.anchor == RepeatAnchor.SCHEDULE) rule.nextAfter(after, start) else null
}
