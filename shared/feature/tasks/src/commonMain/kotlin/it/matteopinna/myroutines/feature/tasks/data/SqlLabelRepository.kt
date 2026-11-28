package it.matteopinna.myroutines.feature.tasks.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.designsystem.theme.LABEL_COLOR_COUNT
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.LabelRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

internal class SqlLabelRepository(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val tasks: SqlTaskRepository,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) : LabelRepository {
    private val labels = database.labelQueries

    override fun observeCategories(): Flow<List<Label>> =
        labels.selectCategories().asFlow().mapToList(dispatchers.io).map { rows ->
            rows.map { Label(it.id, it.name, it.color.toInt()) }
        }

    override fun observeTags(): Flow<List<Label>> =
        labels.selectTags().asFlow().mapToList(dispatchers.io).map { rows ->
            rows.map { Label(it.id, it.name, it.color.toInt()) }
        }

    override suspend fun saveCategory(label: Label): Outcome<String> {
        validName(label.name)?.let { return it }
        return database.write(dispatchers) {
            val now = now()
            val existing = label.id.takeIf { it.isNotBlank() }?.let { labels.selectCategory(it).executeAsOneOrNull() }
            val id = existing?.id ?: ids.newId()
            if (existing == null) {
                val position = labels.maxCategoryPosition().executeAsOne() + 1
                val color = if (label.id.isBlank()) position.toInt() % LABEL_COLOR_COUNT else label.color
                labels.insertCategory(id, label.name.trim(), color.toLong(), position, now, now)
            } else {
                labels.updateCategory(name = label.name.trim(), color = label.color.toLong(), updatedAt = now, id = id)
            }
            recordCategory(id)
            id
        }
    }

    override suspend fun deleteCategory(id: String): Outcome<Unit> =
        database.write(dispatchers) {
            val now = now()
            val linked = database.taskQueries.selectIdsForCategory(id).executeAsList()
            database.taskQueries.clearCategory(updatedAt = now, categoryId = id)
            linked.forEach(tasks::recordTask)
            labels.deleteCategory(deletedAt = now, updatedAt = now, id = id)
            recordCategory(id)
        }

    override suspend fun tagNamed(name: String): Outcome<String> {
        validName(name)?.let { return it }
        return database.write(dispatchers) {
            labels.selectTagByName(name.trim()).executeAsOneOrNull()?.id ?: insertTag(name.trim())
        }
    }

    override suspend fun saveTag(label: Label): Outcome<String> {
        validName(label.name)?.let { return it }
        return database.write(dispatchers) {
            val existing = label.id.takeIf { it.isNotBlank() }?.let { labels.selectTag(it).executeAsOneOrNull() }
            if (existing == null) {
                insertTag(label.name.trim())
            } else {
                labels.updateTag(
                    name = label.name.trim(),
                    color = label.color.toLong(),
                    updatedAt = now(),
                    id = existing.id,
                )
                recordTag(existing.id)
                existing.id
            }
        }
    }

    override suspend fun deleteTag(id: String): Outcome<Unit> =
        database.write(dispatchers) {
            labels.deleteTag(deletedAt = now(), updatedAt = now(), id = id)
            recordTag(id)
        }

    /** Adds and removes links so the task ends up with exactly [tagIds]. */
    override suspend fun setTaskTags(taskId: String, tagIds: Set<String>): Outcome<Unit> =
        database.write(dispatchers) { linkTaskTags(taskId, tagIds, now()) }

    /** Adds and removes links so the project ends up with exactly [tagIds]. */
    override suspend fun setProjectTags(projectId: String, tagIds: Set<String>): Outcome<Unit> =
        database.write(dispatchers) { linkProjectTags(projectId, tagIds, now()) }

    /** Same as [setTaskTags] inside the caller's transaction; tags deleted meanwhile are skipped. */
    internal fun linkTaskTags(taskId: String, tagIds: Set<String>, now: Long) {
        val links = labels.selectTaskTagLinks(taskId).executeAsList().filter { it.deleted_at == null }
        links.filter { it.tag_id !in tagIds }.forEach { link ->
            labels.setTaskTagDeleted(deletedAt = now, updatedAt = now, id = link.id)
            recordTaskTag(link.id)
        }
        val present = links.map { it.tag_id }.toSet()
        (tagIds - present).filter(::tagExists).forEach { tagId ->
            val id = ids.newId()
            labels.insertTaskTag(id, taskId, tagId, now, now)
            recordTaskTag(id)
        }
    }

    internal fun linkProjectTags(projectId: String, tagIds: Set<String>, now: Long) {
        val links = labels.selectProjectTagLinks(projectId).executeAsList().filter { it.deleted_at == null }
        links.filter { it.tag_id !in tagIds }.forEach { link ->
            labels.setProjectTagDeleted(deletedAt = now, updatedAt = now, id = link.id)
            recordProjectTag(link.id)
        }
        val present = links.map { it.tag_id }.toSet()
        (tagIds - present).filter(::tagExists).forEach { tagId ->
            val id = ids.newId()
            labels.insertProjectTag(id, projectId, tagId, now, now)
            recordProjectTag(id)
        }
    }

    private fun tagExists(id: String): Boolean =
        labels.selectTag(id).executeAsOneOrNull()?.let { it.deleted_at == null } == true

    private fun recordProjectTag(id: String) {
        val row = labels.selectProjectTagLink(id).executeAsOne()
        val operation = if (row.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE
        outbox.record(
            SyncPayloads.PROJECT_TAG,
            id,
            row.version,
            operation,
            SyncPayloads.projectTag(row),
            SyncPayloads.VERSION,
        )
    }

    private fun insertTag(name: String): String {
        val id = ids.newId()
        val color = labels.selectTags().executeAsList().size % LABEL_COLOR_COUNT
        labels.insertTag(id, name, color.toLong(), now(), now())
        recordTag(id)
        return id
    }

    private fun validName(name: String): Outcome.Failure? =
        if (name.isBlank()) {
            Outcome.Failure(
                AppError.Validation("name", "Name is empty", AppError.Validation.Reason.MISSING_TEXT),
            )
        } else {
            null
        }

    private fun recordCategory(id: String) {
        val row = labels.selectCategory(id).executeAsOne()
        val operation = if (row.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE
        outbox.record(
            SyncPayloads.CATEGORY,
            id,
            row.version,
            operation,
            SyncPayloads.category(row),
            SyncPayloads.VERSION,
        )
    }

    private fun recordTag(id: String) {
        val row = labels.selectTag(id).executeAsOne()
        val operation = if (row.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE
        outbox.record(SyncPayloads.TAG, id, row.version, operation, SyncPayloads.tag(row), SyncPayloads.VERSION)
    }

    private fun recordTaskTag(id: String) {
        val row = labels.selectTaskTagLink(id).executeAsOne()
        val operation = if (row.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE
        outbox.record(
            SyncPayloads.TASK_TAG,
            id,
            row.version,
            operation,
            SyncPayloads.taskTag(row),
            SyncPayloads.VERSION,
        )
    }

    private fun now(): Long = clock.now().toEpochMilliseconds()
}
