package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.task.SeriesReach
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.Task_recurrence
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/** Spreads a change made to one occurrence, or keeps it from spreading. Runs inside the caller's transaction. */
internal class SeriesEdits(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val ids: IdGenerator,
    private val store: SeriesStore,
    private val moves: SeriesMoves,
) {
    private val tasks = store.tasks
    private val labels = database.labelQueries

    /** What [taskId] passes on to later occurrences; null when it belongs to no series. */
    fun snapshot(taskId: String): String? {
        val row = tasks.selectById(taskId).executeAsOneOrNull()?.takeIf { it.recurrence_id != null } ?: return null
        return SeriesFields.encode(SeriesFields.of(row, tagIds(row.id)))
    }

    /** [taskId] was edited since [before] was taken. */
    fun apply(taskId: String, before: String, reach: SeriesReach) {
        val row = tasks.selectById(taskId).executeAsOneOrNull() ?: return
        val series = row.recurrence_id ?: return
        val old = SeriesFields.decode(before) ?: return
        val new = SeriesFields.of(row, tagIds(taskId))
        if (old == new) return
        if (reach == SeriesReach.THIS) {
            if (row.series_base.isEmpty()) setBase(taskId, before)
            return
        }
        patchBase(taskId, row.series_base, old, new)
        val date = row.occurrence_date ?: return
        store
            .openOccurrences(series)
            .filter { it.id != taskId && (reach == SeriesReach.ALL || it.occurrence_date.orEmpty() > date) }
            .forEach { other ->
                write(other.id, SeriesFields.of(other, tagIds(other.id)).patched(old, new))
                patchBase(other.id, other.series_base, old, new)
            }
    }

    /** The open occurrences of the series of [taskId], as they are now. */
    fun capture(taskId: String): String? {
        val series = tasks.selectById(taskId).executeAsOneOrNull()?.recurrence_id ?: return null
        val schedule = store.series.selectById(series).executeAsOneOrNull() ?: return null
        val kept =
            store.openOccurrences(series).map {
                KeptOccurrence(
                    id = it.id,
                    fields = SeriesFields.encode(SeriesFields.of(it, tagIds(it.id))),
                    base = it.series_base,
                    due = it.due_date,
                    planned = it.planned_date,
                    occurrence = it.occurrence_date,
                )
            }
        return Json.encodeToString(KeptSeries.serializer(), KeptSeries.of(schedule, kept))
    }

    fun restore(captured: String) {
        val before = Json.decodeFromString(KeptSeries.serializer(), captured)
        before.occurrences.forEach { kept ->
            val fields = SeriesFields.decode(kept.fields) ?: return@forEach
            write(kept.id, fields)
            setBase(kept.id, kept.base)
            val row = tasks.selectById(kept.id).executeAsOne()
            val days = Triple(row.due_date, row.planned_date, row.occurrence_date)
            if (days != Triple(kept.due, kept.planned, kept.occurrence)) {
                moves.setDays(row, kept.due, kept.planned, kept.occurrence)
            }
        }
        val schedule = store.series.selectById(before.id).executeAsOneOrNull() ?: return
        if (KeptSeries.of(schedule, before.occurrences) != before) {
            moves.save(schedule, before.start, before.days, before.next, before.until)
        }
    }

    private fun patchBase(taskId: String, base: String, old: SeriesFields, new: SeriesFields) {
        val stored = SeriesFields.decode(base) ?: return
        setBase(taskId, SeriesFields.encode(stored.patched(old, new)))
    }

    private fun setBase(taskId: String, base: String) {
        tasks.setSeriesBase(base = base, updatedAt = store.now(), id = taskId)
        store.record(taskId)
    }

    private fun write(taskId: String, fields: SeriesFields) {
        tasks.setSeriesContent(
            title = fields.title,
            notes = fields.notes,
            priority = fields.priority,
            asap = fields.asap,
            hardDeadline = fields.hardDeadline,
            estimate = fields.estimate,
            projectId = fields.projectId,
            categoryId = fields.categoryId,
            tier = fields.tier,
            context = fields.context,
            energy = fields.energy,
            milestoneId = fields.milestoneId,
            placeId = fields.placeId,
            nextPlaceId = fields.nextPlaceId,
            estimateMin = fields.estimateMin,
            estimateMax = fields.estimateMax,
            opportunistic = fields.opportunistic,
            difficulty = fields.difficulty,
            size = fields.size,
            plannedMinute = fields.plannedMinute,
            dueMinute = fields.dueMinute,
            canAnticipate = fields.canAnticipate,
            updatedAt = store.now(),
            id = taskId,
        )
        store.record(taskId)
        setTags(taskId, fields.tagIds.toSet())
    }

    private fun tagIds(taskId: String): List<String> =
        labels
            .selectTaskTagLinks(taskId)
            .executeAsList()
            .filter { it.deleted_at == null }
            .map { it.tag_id }
            .sorted()

    private fun setTags(taskId: String, wanted: Set<String>) {
        val now = store.now()
        val links = labels.selectTaskTagLinks(taskId).executeAsList().filter { it.deleted_at == null }
        links.filter { it.tag_id !in wanted }.forEach {
            labels.setTaskTagDeleted(deletedAt = now, updatedAt = now, id = it.id)
            recordTag(it.id)
        }
        (wanted - links.map { it.tag_id }.toSet()).forEach { tagId ->
            val id = ids.newId()
            labels.insertTaskTag(id, taskId, tagId, now, now)
            recordTag(id)
        }
    }

    private fun recordTag(id: String) {
        val link = labels.selectTaskTagLink(id).executeAsOne()
        val operation = if (link.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE
        outbox.record(
            SyncPayloads.TASK_TAG,
            id,
            link.version,
            operation,
            SyncPayloads.taskTag(link),
            SyncPayloads.VERSION,
        )
    }
}

/** This, with every field that differs between [old] and [new] taken from [new]. */
private fun SeriesFields.patched(old: SeriesFields, new: SeriesFields): SeriesFields {
    val before = old.asJson()
    val changed = new.asJson().filter { (key, value) -> before[key] != value }
    return Json.decodeFromJsonElement(SeriesFields.serializer(), JsonObject(asJson() + changed))
}

private fun SeriesFields.asJson(): JsonObject =
    SeriesFields.json
        .encodeToJsonElement(
            SeriesFields.serializer(),
            this,
        ).jsonObject
