package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.rule.RuleContext
import it.matteopinna.myroutines.core.rule.RuleContextProvider
import it.matteopinna.myroutines.core.rule.RuleEvaluator
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.Task_recurrence
import it.matteopinna.myroutines.feature.tasks.domain.MissedOccurrences
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatAnchor
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/** Creates the occurrences of a series that are due. */
internal class SeriesGenerator(
    private val clock: Clock,
    private val zones: ZoneProvider,
    private val signals: RuleContextProvider,
    private val store: SeriesStore,
    private val factory: OccurrenceFactory,
    private val upkeep: SeriesUpkeep,
) {
    private val series = store.series
    private val tasks = store.tasks

    /** Creates the occurrences that are due, then closes missed ones when the series skips them. */
    fun ensure(recurrenceId: String, today: LocalDate): List<CreatedOccurrence> {
        val row = series.selectById(recurrenceId).executeAsOneOrNull() ?: return emptyList()
        if (row.deleted_at != null || row.ended_at != null) return emptyList()
        val rule = row.toRule()
        val created = generate(row, rule, today)
        if (rule.missed == MissedOccurrences.SKIP) upkeep.skipMissed(row.id, today)
        return created
    }

    private fun generate(row: Task_recurrence, rule: RecurrenceRule, today: LocalDate): List<CreatedOccurrence> {
        val start = LocalDate.parse(row.start_date)
        val schedule = rule.anchor == RepeatAnchor.SCHEDULE
        var next = row.next_date?.let(LocalDate::parse)
        if (schedule && rule.missed == MissedOccurrences.SKIP) next = latestDue(rule, next, start, today)
        val completionHorizon = !schedule && rule.horizonDays > 0
        val run =
            SeriesRun(
                recurrenceId = row.id,
                rule = rule,
                start = start,
                horizon = today.plus(rule.horizonDays, DateTimeUnit.DAY),
                existingDates = if (completionHorizon) occurrenceDates(row.id) else mutableSetOf(),
                next = next,
                generated = row.generated,
            )
        while (run.next != null && run.created.size < MAX_PER_RUN) {
            if (!step(run)) break
        }
        saveProgress(row, run)
        return run.created
    }

    /** Handles the next date of the series; false when nothing more can be created now. */
    private fun step(run: SeriesRun): Boolean {
        val day = run.next ?: return false
        val rule = run.rule
        if (rule.maxCount != null && run.generated >= rule.maxCount) {
            run.next = null
            return false
        }
        if (run.completionHorizon && day.toString() in run.existingDates) {
            run.next = rule.nextFromCompletion(day)
            return true
        }
        if (!isDue(run, day)) return false
        if (!conditionHolds(rule, day)) {
            run.next = following(rule, day, run.start)
            return true
        }
        return create(run, day)
    }

    private fun isDue(run: SeriesRun, day: LocalDate): Boolean {
        if (store.openOccurrences(run.recurrenceId).isEmpty()) return true
        val ahead = run.rule.anchor == RepeatAnchor.SCHEDULE || run.completionHorizon
        return ahead && day <= run.horizon
    }

    private fun create(run: SeriesRun, day: LocalDate): Boolean {
        val template = tasks.selectLatestOccurrence(run.recurrenceId).executeAsOneOrNull() ?: return false
        run.created += CreatedOccurrence(factory.create(template, run.recurrenceId, day), template.id)
        if (run.completionHorizon) run.existingDates += day.toString()
        run.generated++
        run.next = following(run.rule, day, run.start)
        return true
    }

    private fun saveProgress(row: Task_recurrence, run: SeriesRun) {
        if (run.next?.toString() == row.next_date && run.generated == row.generated) return
        series.advance(
            nextDate = run.next?.toString(),
            generated = run.generated,
            updatedAt = store.now(),
            id = row.id,
        )
        store.recordSeries(row.id)
    }

    /** Where one pass of generation over a series stands. */
    private class SeriesRun(
        val recurrenceId: String,
        val rule: RecurrenceRule,
        val start: LocalDate,
        val horizon: LocalDate,
        val existingDates: MutableSet<String>,
        var next: LocalDate?,
        var generated: Long,
    ) {
        val completionHorizon = rule.anchor != RepeatAnchor.SCHEDULE && rule.horizonDays > 0
        val created = mutableListOf<CreatedOccurrence>()
    }

    private fun occurrenceDates(recurrenceId: String): MutableSet<String> =
        tasks
            .selectOccurrences(recurrenceId)
            .executeAsList()
            .mapNotNull { it.occurrence_date }
            .toMutableSet()

    /** After a long pause only the latest due occurrence is worth creating. */
    private fun latestDue(rule: RecurrenceRule, from: LocalDate?, start: LocalDate, today: LocalDate): LocalDate? {
        var next = from
        while (next != null && next < today) {
            next = rule.nextAfter(next, start)?.takeIf { it <= today } ?: break
        }
        return next
    }

    /** The day after [day] in the series; without a horizon, one counted from completion waits to be closed. */
    private fun following(rule: RecurrenceRule, day: LocalDate, start: LocalDate): LocalDate? =
        when {
            rule.anchor == RepeatAnchor.SCHEDULE -> rule.nextAfter(day, start)
            rule.horizonDays > 0 -> rule.nextFromCompletion(day)
            else -> null
        }

    private fun conditionHolds(rule: RecurrenceRule, day: LocalDate): Boolean {
        val condition = rule.condition ?: return true
        val context =
            RuleContext(
                now = clock.now().toLocalDateTime(zones.current()).time,
                today = day,
                places = signals.places(),
                calendarDays = signals.calendarDays(),
            )
        return RuleEvaluator.isSatisfied(condition, context)
    }

    private companion object {
        /** A safety cap: a daily series left alone for months must not flood the list in one go. */
        const val MAX_PER_RUN = 62
    }
}
