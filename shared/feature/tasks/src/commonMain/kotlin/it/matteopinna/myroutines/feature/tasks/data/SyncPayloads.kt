package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.database.Category
import it.matteopinna.myroutines.database.Checklist_item
import it.matteopinna.myroutines.database.Custom_field
import it.matteopinna.myroutines.database.Custom_field_value
import it.matteopinna.myroutines.database.Inbox_item
import it.matteopinna.myroutines.database.Item_template
import it.matteopinna.myroutines.database.Project_event
import it.matteopinna.myroutines.database.Project_link
import it.matteopinna.myroutines.database.Project_milestone
import it.matteopinna.myroutines.database.Project_tag
import it.matteopinna.myroutines.database.Tag
import it.matteopinna.myroutines.database.Task_dependency
import it.matteopinna.myroutines.database.Task_recurrence
import it.matteopinna.myroutines.database.Task_tag
import it.matteopinna.myroutines.database.task.TaskSync
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import it.matteopinna.myroutines.database.Project as ProjectRow
import it.matteopinna.myroutines.database.Task as TaskRow

/** Versioned sync DTOs, kept apart from both the domain model and the local schema (spec §15). */
internal object SyncPayloads {
    const val TASK = TaskSync.ENTITY
    const val CHECKLIST_ITEM = "checklist_item"
    const val INBOX_ITEM = "inbox_item"
    const val PROJECT = "project"
    const val CATEGORY = "category"
    const val TAG = "tag"
    const val TASK_TAG = "task_tag"
    const val TASK_RECURRENCE = "task_recurrence"
    const val TASK_DEPENDENCY = "task_dependency"
    const val PROJECT_MILESTONE = "project_milestone"
    const val PROJECT_LINK = "project_link"
    const val PROJECT_TAG = "project_tag"
    const val PROJECT_EVENT = "project_event"
    const val CUSTOM_FIELD = "custom_field"
    const val CUSTOM_FIELD_VALUE = "custom_field_value"
    const val ITEM_TEMPLATE = "item_template"

    /**
     * 2: tasks carry projectId and categoryId; projects, categories and tags added. 3: task tier.
     * 4: series and dependencies. 5: task context and energy. 6: task milestone, project milestones and links.
     * 7: project parent, project tags and history, custom fields and values, templates. 8: dependency operator.
     */
    const val VERSION = 8L

    private val json = Json { encodeDefaults = true }

    fun task(row: TaskRow): String = TaskSync.payload(row)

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
                parentId = row.parent_id,
            ),
        )

    fun projectTag(row: Project_tag): String =
        json.encodeToString(
            ProjectTagPayload(
                row.id,
                row.project_id,
                row.tag_id,
                row.created_at,
                row.updated_at,
                row.deleted_at,
                row.version,
            ),
        )

    fun projectEvent(row: Project_event): String =
        json.encodeToString(
            ProjectEventPayload(
                row.id,
                row.project_id,
                row.kind,
                row.old_value,
                row.new_value,
                row.happened_at,
                row.updated_at,
                row.deleted_at,
                row.version,
            ),
        )

    fun customField(row: Custom_field): String =
        json.encodeToString(
            CustomFieldPayload(
                row.id,
                row.scope,
                row.name,
                row.kind,
                row.config,
                row.position,
                row.updated_at,
                row.deleted_at,
                row.version,
            ),
        )

    fun customFieldValue(row: Custom_field_value): String =
        json.encodeToString(
            CustomFieldValuePayload(
                row.id,
                row.field_id,
                row.entity_id,
                row.value_,
                row.updated_at,
                row.deleted_at,
                row.version,
            ),
        )

    fun template(row: Item_template): String =
        json.encodeToString(
            TemplatePayload(
                row.id,
                row.kind,
                row.name,
                row.description,
                row.payload,
                row.payload_version,
                row.updated_at,
                row.deleted_at,
                row.version,
            ),
        )

    fun milestone(row: Project_milestone): String =
        json.encodeToString(
            MilestonePayload(
                row.id,
                row.project_id,
                row.title,
                row.notes,
                row.due_date,
                row.reached_at,
                row.position,
                row.created_at,
                row.updated_at,
                row.deleted_at,
                row.version,
            ),
        )

    fun link(row: Project_link): String =
        json.encodeToString(
            LinkPayload(
                row.id,
                row.project_id,
                row.kind,
                row.title,
                row.url,
                row.target_id,
                row.position,
                row.created_at,
                row.updated_at,
                row.deleted_at,
                row.version,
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

    fun recurrence(row: Task_recurrence): String =
        json.encodeToString(
            RecurrencePayload(
                id = row.id,
                frequency = row.frequency,
                interval = row.interval,
                days = row.days,
                anchor = row.anchor,
                startDate = row.start_date,
                nextDate = row.next_date,
                untilDate = row.until_date,
                maxCount = row.max_count,
                generated = row.generated,
                horizonDays = row.horizon_days,
                missed = row.missed,
                keepDays = row.keep_days,
                endedAt = row.ended_at,
                createdAt = row.created_at,
                updatedAt = row.updated_at,
                deletedAt = row.deleted_at,
                version = row.version,
            ),
        )

    fun dependency(row: Task_dependency): String =
        json.encodeToString(
            DependencyPayload(
                id = row.id,
                taskId = row.task_id,
                dependsOnId = row.depends_on_id,
                kind = row.kind,
                operator = row.dependency_operator,
                createdAt = row.created_at,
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
    val parentId: String? = null,
)

@Serializable
internal data class ProjectTagPayload(
    val id: String,
    val projectId: String,
    val tagId: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
)

@Serializable
internal data class ProjectEventPayload(
    val id: String,
    val projectId: String,
    val kind: String,
    val oldValue: String?,
    val newValue: String?,
    val happenedAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
)

@Serializable
internal data class CustomFieldPayload(
    val id: String,
    val scope: String,
    val name: String,
    val kind: String,
    val config: String,
    val position: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
)

@Serializable
internal data class CustomFieldValuePayload(
    val id: String,
    val fieldId: String,
    val entityId: String,
    val value: String,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
)

@Serializable
internal data class TemplatePayload(
    val id: String,
    val kind: String,
    val name: String,
    val description: String,
    val payload: String,
    val payloadVersion: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
)

@Serializable
internal data class MilestonePayload(
    val id: String,
    val projectId: String,
    val title: String,
    val notes: String,
    val dueDate: String?,
    val reachedAt: Long?,
    val position: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
)

@Serializable
internal data class LinkPayload(
    val id: String,
    val projectId: String,
    val kind: String,
    val title: String,
    val url: String?,
    val targetId: String?,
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

@Serializable
internal data class RecurrencePayload(
    val id: String,
    val frequency: String,
    val interval: Long,
    val days: Long,
    val anchor: String,
    val startDate: String,
    val nextDate: String?,
    val untilDate: String?,
    val maxCount: Long?,
    val generated: Long,
    val horizonDays: Long,
    val missed: String,
    val keepDays: Long?,
    val endedAt: Long?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
)

@Serializable
internal data class DependencyPayload(
    val id: String,
    val taskId: String,
    val dependsOnId: String,
    val kind: String,
    val operator: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
)
