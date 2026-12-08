package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import it.matteopinna.myroutines.database.Task as TaskRow

/** Creates the next occurrence of a series from its latest one, with tags, checklist and prerequisites. */
internal class OccurrenceFactory(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val ids: IdGenerator,
    private val store: SeriesStore,
) {
    private val tasks = store.tasks

    fun create(latest: TaskRow, recurrenceId: String, day: LocalDate): String {
        // A change made only to the latest occurrence is not passed on.
        val base = SeriesFields.decode(latest.series_base)
        val template = base?.onto(latest) ?: latest
        val id = ids.newId()
        val now = store.now()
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
        template.template_id?.let { tasks.setTemplate(templateId = it, id = id) }
        tasks.copyCompletionRule(rule = template.completion_rule, id = id)
        tasks.setPlaces(placeId = template.place_id, nextPlaceId = template.next_place_id, id = id)
        copySchedule(template, id, day, usesPlanned)
        // The occurrence has either the deadline or the planned day: a time goes only with its own.
        tasks.setKind(
            size = template.size,
            plannedMinute = template.planned_minute.takeIf { usesPlanned },
            dueMinute = template.due_minute.takeUnless { usesPlanned },
            canAnticipate = template.can_anticipate,
            id = id,
        )
        database.taskStateChangeQueries.insert(id, null, TaskState.TODO.name, now, outbox.deviceId(), null)
        store.record(id)
        copyTags(base?.tagIds ?: linkedTags(template.id), id, now)
        copyChecklist(template.id, id, now)
        copyDependencies(template.id, id, now)
        return id
    }

    /**
     * Start, "not before" and preferred day keep their distance from the day the series moves: the first deadline of the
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
        val earliest = moved(template.earliest_date)
        tasks.setSchedule(
            // Never after the new deadline, even when the template's own dates were edited apart.
            startDate = (if (!usesPlanned && start != null && start > day) day else start)?.toString(),
            preferredDate = moved(template.preferred_date)?.toString(),
            estimateMin = template.estimate_min_minutes,
            estimateMax = template.estimate_max_minutes,
            opportunistic = template.opportunistic,
            difficulty = template.difficulty,
            earliestDate = (if (!usesPlanned && earliest != null && earliest > day) day else earliest)?.toString(),
            // The time left belongs to one occurrence (ADR 0022).
            remainingMinutes = null,
            remainingBaseline = null,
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

    private fun linkedTags(taskId: String): List<String> =
        database.labelQueries
            .selectTaskTagLinks(taskId)
            .executeAsList()
            .filter { it.deleted_at == null }
            .map { it.tag_id }

    private fun copyTags(tagIds: List<String>, to: String, now: Long) {
        val labels = database.labelQueries
        tagIds.forEach { tagId ->
            val id = ids.newId()
            labels.insertTaskTag(id, to, tagId, now, now)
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
        val items = checklist.selectForTask(from).executeAsList()
        val copies = items.associate { it.id to ids.newId() }
        items.forEach { item ->
            val id = copies.getValue(item.id)
            checklist.insert(
                id,
                to,
                item.title,
                item.position,
                now,
                now,
                item.parent_id?.let(copies::get),
                item.section,
            )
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
}
