package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.rule.EmptyRuleContextProvider
import it.matteopinna.myroutines.core.rule.RuleContextProvider
import it.matteopinna.myroutines.core.task.SeriesReach
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import it.matteopinna.myroutines.database.Task as TaskRow

/**
 * Series bookkeeping. Every function runs inside the caller's transaction and records its changes for sync.
 * The series keeps a cursor, next_date: the day of the next occurrence still to create.
 */
class TaskRecurrences(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val zones: ZoneProvider,
    private val signals: RuleContextProvider = EmptyRuleContextProvider,
) {
    private val store = SeriesStore(database, outbox, clock)
    private val rules = SeriesRules(ids, store)
    private val closing = SeriesClosing(store)
    private val upkeep = SeriesUpkeep(store)
    private val factory = OccurrenceFactory(database, outbox, store)
    private val generator = SeriesGenerator(clock, zones, signals, store, factory, upkeep)
    private val moves = SeriesMoves(store)
    private val restart = SeriesRestart(store)
    private val edits = SeriesEdits(database, outbox, ids, store, moves)

    fun snapshot(taskId: String): String? = edits.snapshot(taskId)

    fun applyEdit(taskId: String, before: String, reach: SeriesReach) = edits.apply(taskId, before, reach)

    fun capture(taskId: String): String? = edits.capture(taskId)

    fun restore(captured: String) = edits.restore(captured)

    fun moveDays(taskId: String, plannedFrom: LocalDate?, dueFrom: LocalDate?, reach: SeriesReach) =
        moves.move(taskId, plannedFrom, dueFrom, reach)

    fun carriesPlannedDay(taskId: String): Boolean =
        database.taskQueries
            .selectById(taskId)
            .executeAsOneOrNull()
            ?.takeIf { store.activeSeries(it) != null }
            ?.keepsPlannedDay() == true

    fun isNewSeries(taskId: String): Boolean =
        database.taskQueries
            .selectById(taskId)
            .executeAsOneOrNull()
            ?.let(restart::isNew) == true

    /** The series was set up a moment ago and its task has a day now: it starts again from that day. */
    fun restartIfNew(taskId: String, today: LocalDate): Boolean {
        val task = database.taskQueries.selectById(taskId).executeAsOneOrNull() ?: return false
        val rule = restart.detach(task) ?: return false
        val detached = database.taskQueries.selectById(taskId).executeAsOne()
        ensure(rules.write(detached, rule, today), today)
        return true
    }

    fun removeFollowing(taskId: String) = moves.removeFollowing(taskId, today())

    /** Removes the open occurrences still to come, keeps the past ones not done as history, and stops it. */
    fun removeAll(recurrenceId: String) {
        moves.removeOpen(recurrenceId, today())
        stop(recurrenceId)
    }

    private fun today(): LocalDate = clock.now().toLocalDateTime(zones.current()).date

    /**
     * The task of the repetition on [day], created now if it was only foreseen; null when the series is over.
     * It counts among the times of the series, whose next day does not change.
     */
    fun createOccurrence(recurrenceId: String, day: LocalDate): CreatedOccurrence? {
        val row = store.series.selectById(recurrenceId).executeAsOneOrNull()
        if (row == null || row.deleted_at != null || row.ended_at != null) return null
        val existing =
            database.taskQueries
                .selectOccurrences(recurrenceId)
                .executeAsList()
                .firstOrNull { it.occurrence_date == day.toString() }
        if (existing != null) return CreatedOccurrence(existing.id, existing.id)
        val template = store.template(recurrenceId, row.next_date) ?: return null
        val id = factory.create(template, recurrenceId, day)
        store.series.advance(row.next_date, row.generated + 1, store.now(), recurrenceId)
        store.recordSeries(recurrenceId)
        return CreatedOccurrence(id, template.id)
    }

    /** Makes [task] the first occurrence of a new series, or changes the rule of its series. */
    fun setRule(task: TaskRow, rule: RecurrenceRule, today: LocalDate): List<CreatedOccurrence> =
        ensure(rules.write(task, rule, today), today)

    fun stop(recurrenceId: String) = setEnded(recurrenceId, store.now())

    fun resume(recurrenceId: String) = setEnded(recurrenceId, null)

    /** An occurrence was completed, cancelled or skipped: series counted from completion move on from [closedOn]. */
    fun onClosed(task: TaskRow, closedOn: LocalDate, today: LocalDate): List<CreatedOccurrence> {
        val recurrenceId = closing.close(task, closedOn) ?: return emptyList()
        return ensure(recurrenceId, today)
    }

    /**
     * An occurrence was reopened (often an undo): the occurrences created after it are taken back while
     * nobody touched them, so the series does not end up with two open copies.
     */
    fun onReopened(task: TaskRow) = closing.reopen(task)

    /** Daily upkeep of every active series: new occurrences, missed ones skipped, old ones removed. */
    fun maintainAll(today: LocalDate): List<CreatedOccurrence> =
        store.series.selectActive().executeAsList().flatMap { row ->
            upkeep.removeDoubles(row.id)
            upkeep.plantTimedDays(row.id)
            ensure(row.id, today).also { upkeep.purge(row) }
        }

    /** Creates the occurrences that are due, then closes missed ones when the series skips them. */
    fun ensure(recurrenceId: String, today: LocalDate): List<CreatedOccurrence> =
        generator.ensure(recurrenceId, today)

    private fun setEnded(recurrenceId: String, endedAt: Long?) {
        store.series.setEnded(endedAt = endedAt, updatedAt = store.now(), id = recurrenceId)
        store.recordSeries(recurrenceId)
    }

    companion object {
        /** State history reasons written by the app, not typed by the user. */
        const val REASON_SKIPPED = "SKIPPED"
        const val REASON_MISSED = "MISSED"
    }
}
