package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.database.Category
import it.matteopinna.myroutines.database.Checklist_item
import it.matteopinna.myroutines.database.Inbox_item
import it.matteopinna.myroutines.database.Tag
import it.matteopinna.myroutines.database.Task_tag
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import it.matteopinna.myroutines.database.Project as ProjectRow
import it.matteopinna.myroutines.database.Task as TaskRow

/** Versioned sync DTOs, kept apart from both the domain model and the local schema (spec §15). */
internal object SyncPayloads {
    const val TASK = "task"
    const val CHECKLIST_ITEM = "checklist_item"
    const val INBOX_ITEM = "inbox_item"
    const val PROJECT = "project"
    const val CATEGORY = "category"
    const val TAG = "tag"
    const val TASK_TAG = "task_tag"

    /** 2: tasks carry projectId and categoryId; projects, categories and tags added. */
    const val VERSION = 3L

    private val json = Json { encodeDefaults = true }

    fun task(row: TaskRow): String =
        json.encodeToString(
            TaskPayload(
                id = row.id,
                parentId = row.parent_id,
                title = row.title,
                notes = row.notes,
                state = row.state,
                priority = row.priority,
                asap = row.asap != 0L,
                dueDate = row.due_date,
                hardDeadline = row.hard_deadline != 0L,
                plannedDate = row.planned_date,
                estimateMinutes = row.estimate_minutes,
                position = row.position,
                sourceInboxId = row.source_inbox_id,
                createdAt = row.created_at,
                updatedAt = row.updated_at,
                completedAt = row.completed_at,
                deletedAt = row.deleted_at,
                version = row.version,
                projectId = row.project_id,
                categoryId = row.category_id,
                tier = row.tier,
            ),
        )

    fun project(row: ProjectRow): String =
        json.encodeToString(
            ProjectPayload(
                id = row.id,
                name = row.name,
                objective = row.objective,
                notes = row.notes,
                state = row.state,
                priority = row.priority,
                startDate = row.start_date,
                dueDate = row.due_date,
                categoryId = row.category_id,
                color = row.color,
                position = row.position,
                createdAt = row.created_at,
                updatedAt = row.updated_at,
                deletedAt = row.deleted_at,
                version = row.version,
            ),
        )

    fun category(row: Category): String =
        json.encodeToString(
            LabelPayload(row.id, row.name, row.color, row.position, row.updated_at, row.deleted_at, row.version),
        )

    fun tag(row: Tag): String =
        json.encodeToString(LabelPayload(row.id, row.name, row.color, 0, row.updated_at, row.deleted_at, row.version))

    fun taskTag(row: Task_tag): String =
        json.encodeToString(
            TaskTagPayload(
                row.id,
                row.task_id,
                row.tag_id,
                row.created_at,
                row.updated_at,
                row.deleted_at,
                row.version,
            ),
        )

    fun checklistItem(row: Checklist_item): String =
        json.encodeToString(
            ChecklistItemPayload(
                id = row.id,
                taskId = row.task_id,
                title = row.title,
                done = row.done != 0L,
                required = row.required != 0L,
                position = row.position,
                updatedAt = row.updated_at,
                deletedAt = row.deleted_at,
                version = row.version,
            ),
        )

    fun inboxItem(row: Inbox_item): String =
        json.encodeToString(
            InboxItemPayload(
                id = row.id,
                rawText = row.raw_text,
                source = row.source,
                createdAt = row.created_at,
                updatedAt = row.updated_at,
                processedAt = row.processed_at,
                convertedType = row.converted_type,
                convertedId = row.converted_id,
                deletedAt = row.deleted_at,
                version = row.version,
            ),
        )
}

@Serializable
internal data class TaskPayload(
    val id: String,
    val parentId: String?,
    val title: String,
    val notes: String,
    val state: String,
    val priority: Long,
    val asap: Boolean,
    val dueDate: String?,
    val hardDeadline: Boolean,
    val plannedDate: String?,
    val estimateMinutes: Long?,
    val position: Long,
    val sourceInboxId: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val completedAt: Long?,
    val deletedAt: Long?,
    val version: Long,
    val projectId: String?,
    val categoryId: String?,
    val tier: String,
)

@Serializable
internal data class ProjectPayload(
    val id: String,
    val name: String,
    val objective: String,
    val notes: String,
    val state: String,
    val priority: Long,
    val startDate: String?,
    val dueDate: String?,
    val categoryId: String?,
    val color: Long,
    val position: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
)

@Serializable
internal data class LabelPayload(
    val id: String,
    val name: String,
    val color: Long,
    val position: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
)

@Serializable
internal data class TaskTagPayload(
    val id: String,
    val taskId: String,
    val tagId: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
)

@Serializable
internal data class ChecklistItemPayload(
    val id: String,
    val taskId: String,
    val title: String,
    val done: Boolean,
    val required: Boolean,
    val position: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
)

@Serializable
internal data class InboxItemPayload(
    val id: String,
    val rawText: String,
    val source: String,
    val createdAt: Long,
    val updatedAt: Long,
    val processedAt: Long?,
    val convertedType: String?,
    val convertedId: String?,
    val deletedAt: Long?,
    val version: Long,
)
