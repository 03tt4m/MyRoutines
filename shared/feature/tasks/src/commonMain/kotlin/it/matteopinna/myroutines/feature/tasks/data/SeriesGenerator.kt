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
        val recurrenceId = row.id
        val start = LocalDate.parse(row.start_date)
        val schedule = rule.anchor == RepeatAnchor.SCHEDULE
        val completionHorizon = !schedule && rule.horizonDays > 0
        val existingDates = if (completionHorizon) occurrenceDates(recurrenceId) else mutableSetOf()
        var next = row.next_date?.let(LocalDate::parse)
        var generated = row.generated
        val created = mutableListOf<CreatedOccurrence>()
        if (schedule && rule.missed == MissedOccurrences.SKIP) next = latestDue(rule, next, start, today)
        val horizon = today.plus(rule.horizonDays, DateTimeUnit.DAY)
        while (next != null && created.size < MAX_PER_RUN) {
            if (rule.maxCount != null && generated >= rule.maxCount) {
                next = null
                break
            }
            if (completionHorizon && next.toString() in existingDates) {
                next = rule.nextFromCompletion(next)
                continue
            }
            val noneOpen = store.openOccurrences(recurrenceId).isEmpty()
            val due = noneOpen || ((schedule || completionHorizon) && next <= horizon)
            if (!due) break
            if (!conditionHolds(rule, next)) {
                next = following(rule, next, start)
                continue
            }
            val template = tasks.selectLatestOccurrence(recurrenceId).executeAsOneOrNull() ?: break
            created += CreatedOccurrence(factory.create(template, recurrenceId, next), template.id)
            if (completionHorizon) existingDates += next.toString()
            generated++
            next = following(rule, next, start)
        }
        if (next?.toString() != row.next_date || generated != row.generated) {
            series.advance(
                nextDate = next?.toString(),
                generated = generated,
                updatedAt = store.now(),
                id = recurrenceId,
            )
            store.recordSeries(recurrenceId)
        }
        return created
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
            val after = rule.nextAfter(next, start) ?: break
            if (after > today) break
            next = after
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
