package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.rule.EmptyRuleContextProvider
import it.matteopinna.myroutines.core.rule.RuleContext
import it.matteopinna.myroutines.core.rule.RuleContextProvider
import it.matteopinna.myroutines.core.rule.RuleEvaluator
import it.matteopinna.myroutines.core.rule.RuleNodeCodec
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.Task_recurrence
import it.matteopinna.myroutines.feature.tasks.domain.MissedOccurrences
import it.matteopinna.myroutines.feature.tasks.domain.MonthlyBy
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatAnchor
import it.matteopinna.myroutines.feature.tasks.domain.RepeatFrequency
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.daysFromMask
import it.matteopinna.myroutines.feature.tasks.domain.toMask
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import it.matteopinna.myroutines.database.Task as TaskRow

/** A new occurrence and the one it was copied from, whose reminders it takes after the transaction. */
data class CreatedOccurrence(
    val id: String,
    val templateId: String,
)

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
    private val series = database.taskRecurrenceQueries
    private val tasks = database.taskQueries

    /** Makes [task] the first occurrence of a new series, or changes the rule of its series. */
    fun setRule(task: TaskRow, rule: RecurrenceRule, today: LocalDate): List<CreatedOccurrence> {
        val start = task.occurrence_date?.let(LocalDate::parse) ?: anchorDay(task, today)
        val existing = task.recurrence_id?.let { series.selectById(it).executeAsOneOrNull() }
        val now = now()
        val id: String
        if (existing == null || existing.deleted_at != null) {
            id = ids.newId()
            series.insert(
                id = id,
                frequency = rule.frequency.name,
                interval = rule.interval.toLong(),
                days = rule.storedDays(),
                anchor = rule.anchor.name,
                start_date = start.toString(),
                next_date = firstNext(rule, start)?.toString(),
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
            record(task.id)
        } else {
            id = existing.id
            // The rule is re-aligned to the latest occurrence, so changing the weekdays never goes back in time.
            val latest = latestDate(id) ?: start
            series.updateRule(
                frequency = rule.frequency.name,
                interval = rule.interval.toLong(),
                days = rule.storedDays(),
                anchor = rule.anchor.name,
                startDate = latest.toString(),
                nextDate = firstNext(rule, latest)?.toString(),
                untilDate = rule.until?.toString(),
                maxCount = rule.maxCount?.toLong(),
                horizonDays = rule.horizonDays.toLong(),
                missed = rule.missed.name,
                keepDays = rule.keepDays?.toLong(),
                condition = RuleNodeCodec.encode(rule.condition),
                updatedAt = now,
                id = id,
            )
            series.setEnded(endedAt = null, updatedAt = now, id = id)
        }
        recordSeries(id)
        return ensure(id, today)
    }

    fun stop(recurrenceId: String) {
        series.setEnded(endedAt = now(), updatedAt = now(), id = recurrenceId)
        recordSeries(recurrenceId)
    }

    fun resume(recurrenceId: String) {
        series.setEnded(endedAt = null, updatedAt = now(), id = recurrenceId)
        recordSeries(recurrenceId)
    }

    /** An occurrence was completed, cancelled or skipped: series counted from completion move on from [closedOn]. */
    fun onClosed(task: TaskRow, closedOn: LocalDate, today: LocalDate): List<CreatedOccurrence> {
        val row = activeSeries(task) ?: return emptyList()
        if (RepeatAnchor.fromStorage(row.anchor) == RepeatAnchor.COMPLETION) {
            val rebaseHorizon = row.horizon_days > 0
            if (rebaseHorizon || openOccurrences(row.id).isEmpty()) {
                val untouched =
                    if (rebaseHorizon) {
                        tasks
                            .selectOccurrences(row.id)
                            .executeAsList()
                            .filter {
                                it.occurrence_date.orEmpty() > closedOn.toString() &&
                                    it.state == TaskState.TODO.name &&
                                    it.version == 1L
                            }
                    } else {
                        emptyList()
                    }
                val timestamp = now()
                untouched.forEach {
                    tasks.setDeleted(deletedAt = timestamp, updatedAt = timestamp, id = it.id)
                    record(it.id)
                }
                val next = row.toRule().nextFromCompletion(closedOn)
                series.advance(
                    nextDate = next?.toString(),
                    generated = row.generated - untouched.size,
                    updatedAt = timestamp,
                    id = row.id,
                )
                recordSeries(row.id)
            }
        }
        return ensure(row.id, today)
    }

    /**
     * An occurrence was reopened (often an undo): the occurrences created after it are taken back while
     * nobody touched them, so the series does not end up with two open copies.
     */
    fun onReopened(task: TaskRow) {
        val row = activeSeries(task) ?: return
        val date = task.occurrence_date ?: return
        val schedule = RepeatAnchor.fromStorage(row.anchor) == RepeatAnchor.SCHEDULE
        // Occurrences created ahead by the horizon belong to the plan, not to this completion.
        if (schedule && row.horizon_days > 0) return
        val untouched =
            tasks
                .selectOccurrences(row.id)
                .executeAsList()
                .filter { it.occurrence_date.orEmpty() > date && it.state == TaskState.TODO.name && it.version == 1L }
        if (untouched.isEmpty()) return
        val now = now()
        untouched.forEach {
            tasks.setDeleted(deletedAt = now, updatedAt = now, id = it.id)
            record(it.id)
        }
        val earliest = untouched.minOf { it.occurrence_date.orEmpty() }
        val next = if (schedule) earliest else null
        series.advance(nextDate = next, generated = row.generated - untouched.size, updatedAt = now, id = row.id)
        recordSeries(row.id)
    }

    /** Daily upkeep of every active series: new occurrences, missed ones skipped, old ones removed. */
    fun maintainAll(today: LocalDate): List<CreatedOccurrence> =
        series.selectActive().executeAsList().flatMap { row ->
            ensure(row.id, today).also { purge(row) }
        }

    /** Creates the occurrences that are due, then closes missed ones when the series skips them. */
    fun ensure(recurrenceId: String, today: LocalDate): List<CreatedOccurrence> {
        var row = series.selectById(recurrenceId).executeAsOneOrNull() ?: return emptyList()
        if (row.deleted_at != null || row.ended_at != null) return emptyList()
        val rule = row.toRule()
        val start = LocalDate.parse(row.start_date)
        val schedule = rule.anchor == RepeatAnchor.SCHEDULE
        val completionHorizon = !schedule && rule.horizonDays > 0
        val existingDates =
            if (completionHorizon) {
                tasks
                    .selectOccurrences(recurrenceId)
                    .executeAsList()
                    .mapNotNull { it.occurrence_date }
                    .toMutableSet()
            } else {
                mutableSetOf()
            }
        var next = row.next_date?.let(LocalDate::parse)
        var generated = row.generated
        val created = mutableListOf<CreatedOccurrence>()
        if (schedule && rule.missed == MissedOccurrences.SKIP) {
            // After a long pause only the latest due occurrence is worth creating.
            while (next != null && next < today) {
                val after = rule.nextAfter(next, start) ?: break
                if (after > today) break
                next = after
            }
        }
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
            val noneOpen = openOccurrences(recurrenceId).isEmpty()
            val due = noneOpen || ((schedule || completionHorizon) && next <= horizon)
            if (!due) break
            if (rule.condition != null) {
                val context =
                    RuleContext(
                        now = clock.now().toLocalDateTime(zones.current()).time,
                        today = next,
                        places = signals.places(),
                        calendarDays = signals.calendarDays(),
                    )
                if (!RuleEvaluator.isSatisfied(rule.condition, context)) {
                    next =
                        when {
                            schedule -> rule.nextAfter(next, start)
                            completionHorizon -> rule.nextFromCompletion(next)
                            else -> null
                        }
                    continue
                }
            }
            val template = tasks.selectLatestOccurrence(recurrenceId).executeAsOneOrNull() ?: break
            created += CreatedOccurrence(createOccurrence(template, recurrenceId, next), template.id)
            if (completionHorizon) existingDates += next.toString()
            generated++
            next =
                when {
                    schedule -> rule.nextAfter(next, start)
                    completionHorizon -> rule.nextFromCompletion(next)
                    else -> null
                }
        }
        if (next?.toString() != row.next_date || generated != row.generated) {
            series.advance(nextDate = next?.toString(), generated = generated, updatedAt = now(), id = recurrenceId)
            recordSeries(recurrenceId)
            row = series.selectById(recurrenceId).executeAsOne()
        }
        if (rule.missed == MissedOccurrences.SKIP) skipMissed(row.id, today)
        return created
    }

    /** Open occurrences before today are closed as missed once a newer one is due. */
    private fun skipMissed(recurrenceId: String, today: LocalDate) {
        val open = openOccurrences(recurrenceId).filter { it.occurrence_date != null }
        val latestDue =
            open.mapNotNull { it.occurrence_date?.let(LocalDate::parse) }.filter { it <= today }.maxOrNull() ?: return
        val now = now()
        open
            .filter { LocalDate.parse(it.occurrence_date!!) < latestDue }
            .forEach {
                tasks.updateState(state = TaskState.CANCELLED.name, completedAt = null, updatedAt = now, id = it.id)
                database.taskStateChangeQueries.insert(
                    it.id,
                    it.state,
                    TaskState.CANCELLED.name,
                    now,
                    outbox.deviceId(),
                    REASON_MISSED,
                )
                record(it.id)
            }
    }

    /** Closed occurrences older than the series keeps are removed; open ones always stay. */
    private fun purge(row: Task_recurrence) {
        val keep = row.keep_days ?: return
        val limit = now() - keep * MILLIS_PER_DAY
        val now = now()
        tasks
            .selectOccurrences(row.id)
            .executeAsList()
            .filter { !TaskState.fromStorage(it.state).isOpen && (it.completed_at ?: it.updated_at) < limit }
            .forEach {
                tasks.setDeleted(deletedAt = now, updatedAt = now, id = it.id)
                record(it.id)
            }
    }

    private fun createOccurrence(template: TaskRow, recurrenceId: String, day: LocalDate): String {
        val id = ids.newId()
        val now = now()
        // The occurrence day goes where the series keeps it: the deadline, or the planned day.
        val usesPlanned = (template.original_due_date ?: template.due_date) == null && template.planned_date != null
        tasks.insertOccurrence(
            id = id,
            parent_id = null,
            title = template.title,
            notes = template.notes,
            state = TaskState.TODO.name,
            priority = template.priority,
            asap = template.asap,
            due_date = if (usesPlanned) null else day.toString(),
            hard_deadline = template.hard_deadline,
            planned_date = if (usesPlanned) day.toString() else null,
            estimate_minutes = template.estimate_minutes,
            position = tasks.maxPosition(null).executeAsOne() + 1,
            source_inbox_id = null,
            created_at = now,
            updated_at = now,
            project_id = template.project_id,
            category_id = template.category_id,
            tier = template.tier,
            recurrence_id = recurrenceId,
            occurrence_date = day.toString(),
        )
        tasks.setContextEnergy(context = template.context, energy = template.energy, id = id)
        template.milestone_id?.let { tasks.setMilestone(milestoneId = it, id = id) }
        tasks.setPlaces(placeId = template.place_id, nextPlaceId = template.next_place_id, id = id)
        copySchedule(template, id, day, usesPlanned)
        database.taskStateChangeQueries.insert(id, null, TaskState.TODO.name, now, outbox.deviceId(), null)
        record(id)
        copyTags(template.id, id, now)
        copyChecklist(template.id, id, now)
        copyDependencies(template.id, id, now)
        return id
    }

    /**
     * Start and preferred day keep their distance from the day the series moves: the first deadline of the
     * template (a postponed one does not stretch the distance), or its planned day.
     */
    private fun copySchedule(template: TaskRow, id: String, day: LocalDate, usesPlanned: Boolean) {
        val anchor =
            if (usesPlanned) {
                template.occurrence_date ?: template.planned_date
            } else {
                template.original_due_date ?: template.due_date ?: template.occurrence_date
            }
        val shift = anchor?.let { LocalDate.parse(it).daysUntil(day) }
        val moved = { date: String? ->
            date?.let { value -> shift?.let { LocalDate.parse(value).plus(it, DateTimeUnit.DAY) } }
        }
        val start = moved(template.start_date)
        tasks.setSchedule(
            // Never after the new deadline, even when the template's own dates were edited apart.
            startDate = (if (!usesPlanned && start != null && start > day) day else start)?.toString(),
            preferredDate = moved(template.preferred_date)?.toString(),
            estimateMin = template.estimate_min_minutes,
            estimateMax = template.estimate_max_minutes,
            opportunistic = template.opportunistic,
            difficulty = template.difficulty,
            id = id,
        )
    }

    /** Every occurrence inherits the series template's prerequisites and their AND/OR operator. */
    private fun copyDependencies(from: String, to: String, now: Long) {
        val dependencies = database.taskDependencyQueries
        dependencies.selectActiveForTask(from).executeAsList().forEach { dependency ->
            // A copied prerequisite must not point back to the template occurrence itself.
            if (dependency.depends_on_id == from) return@forEach
            val id = ids.newId()
            dependencies.insert(
                id = id,
                task_id = to,
                depends_on_id = dependency.depends_on_id,
                kind = dependency.kind,
                dependency_operator = dependency.dependency_operator,
                created_at = now,
                updated_at = now,
            )
            val row = dependencies.selectById(id).executeAsOne()
            outbox.record(
                SyncPayloads.TASK_DEPENDENCY,
                id,
                row.version,
                SyncOperation.UPSERT,
                SyncPayloads.dependency(row),
                SyncPayloads.VERSION,
            )
        }
    }

    private fun copyTags(from: String, to: String, now: Long) {
        val labels = database.labelQueries
        labels.selectTaskTagLinks(from).executeAsList().filter { it.deleted_at == null }.forEach { link ->
            val id = ids.newId()
            labels.insertTaskTag(id, to, link.tag_id, now, now)
            val row = labels.selectTaskTagLink(id).executeAsOne()
            outbox.record(
                SyncPayloads.TASK_TAG,
                id,
                row.version,
                SyncOperation.UPSERT,
                SyncPayloads.taskTag(row),
                SyncPayloads.VERSION,
            )
        }
    }

    /** The checklist comes along unticked: each occurrence is done from scratch. */
    private fun copyChecklist(from: String, to: String, now: Long) {
        val checklist = database.checklistItemQueries
        checklist.selectForTask(from).executeAsList().forEach { item ->
            val id = ids.newId()
            checklist.insert(id, to, item.title, item.position, now, now)
            val row = checklist.selectById(id).executeAsOne()
            outbox.record(
                SyncPayloads.CHECKLIST_ITEM,
                id,
                row.version,
                SyncOperation.UPSERT,
                SyncPayloads.checklistItem(row),
                SyncPayloads.VERSION,
            )
        }
    }

    private fun activeSeries(task: TaskRow): Task_recurrence? =
        task.recurrence_id
            ?.let { series.selectById(it).executeAsOneOrNull() }
            ?.takeIf { it.deleted_at == null && it.ended_at == null }

    private fun openOccurrences(recurrenceId: String): List<TaskRow> =
        tasks.selectOccurrences(recurrenceId).executeAsList().filter { TaskState.fromStorage(it.state).isOpen }

    private fun latestDate(recurrenceId: String): LocalDate? =
        tasks
            .selectLatestOccurrence(recurrenceId)
            .executeAsOneOrNull()
            ?.occurrence_date
            ?.let(LocalDate::parse)

    /** The day a new series repeats from. Without dates it is today, or the start when that is later. */
    private fun anchorDay(task: TaskRow, today: LocalDate): LocalDate =
        (task.due_date ?: task.planned_date)?.let(LocalDate::parse)
            ?: task.start_date?.let(LocalDate::parse)?.let { maxOf(it, today) }
            ?: today

    /** Series counted from completion wait for the first one to be closed. */
    private fun firstNext(rule: RecurrenceRule, from: LocalDate): LocalDate? =
        if (rule.anchor == RepeatAnchor.SCHEDULE) rule.nextAfter(from, from) else null

    private fun record(taskId: String) {
        val row = tasks.selectById(taskId).executeAsOne()
        val operation = if (row.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE
        outbox.record(SyncPayloads.TASK, taskId, row.version, operation, SyncPayloads.task(row), SyncPayloads.VERSION)
    }

    private fun recordSeries(id: String) {
        val row = series.selectById(id).executeAsOne()
        val operation = if (row.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE
        outbox.record(
            SyncPayloads.TASK_RECURRENCE,
            id,
            row.version,
            operation,
            SyncPayloads.recurrence(row),
            SyncPayloads.VERSION,
        )
    }

    private fun now(): Long = clock.now().toEpochMilliseconds()

    companion object {
        /** State history reasons written by the app, not typed by the user. */
        const val REASON_SKIPPED = "SKIPPED"
        const val REASON_MISSED = "MISSED"

        /** A safety cap: a daily series left alone for months must not flood the list in one go. */
        private const val MAX_PER_RUN = 62
        private const val MILLIS_PER_DAY = 86_400_000L
    }
}

internal fun Task_recurrence.toRule(): RecurrenceRule =
    RecurrenceRule(
        frequency = RepeatFrequency.fromStorage(frequency),
        interval = interval.toInt(),
        days = daysFromMask(days and WEEKDAY_BITS),
        anchor = RepeatAnchor.fromStorage(anchor),
        until = until_date?.let(LocalDate::parse),
        maxCount = max_count?.toInt(),
        horizonDays = horizon_days.toInt(),
        missed = MissedOccurrences.fromStorage(missed),
        keepDays = keep_days?.toInt(),
        monthlyBy =
            when {
                frequency != RepeatFrequency.MONTHLY.name -> MonthlyBy.DAY
                days and MONTHLY_LAST_WEEKDAY != 0L -> MonthlyBy.LAST_WEEKDAY
                days and MONTHLY_WEEKDAY != 0L -> MonthlyBy.WEEKDAY
                else -> MonthlyBy.DAY
            },
        condition = RuleNodeCodec.decode(condition),
    )

// task_recurrence.days keeps the weekday bitmask in its low 7 bits; monthly rules mark how they pick the day
// with two higher bits, so no column was needed (older rows never set them).
private const val WEEKDAY_BITS = 0x7FL
private const val MONTHLY_WEEKDAY = 0x80L
private const val MONTHLY_LAST_WEEKDAY = 0x100L

private fun RecurrenceRule.storedDays(): Long =
    days.toMask() or
        when {
            frequency != RepeatFrequency.MONTHLY -> 0L
            monthlyBy == MonthlyBy.WEEKDAY -> MONTHLY_WEEKDAY
            monthlyBy == MonthlyBy.LAST_WEEKDAY -> MONTHLY_LAST_WEEKDAY
            else -> 0L
        }
