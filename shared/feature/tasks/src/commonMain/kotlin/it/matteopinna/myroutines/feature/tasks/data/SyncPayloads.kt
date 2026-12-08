package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.database.Category
import it.matteopinna.myroutines.database.Checklist_item
import it.matteopinna.myroutines.database.Custom_field
import it.matteopinna.myroutines.database.Custom_field_value
import it.matteopinna.myroutines.database.Inbox_item
import it.matteopinna.myroutines.database.Item_template
import it.matteopinna.myroutines.database.Project_tag
import it.matteopinna.myroutines.database.Tag
import it.matteopinna.myroutines.database.Task_dependency
import it.matteopinna.myroutines.database.Task_recurrence
import it.matteopinna.myroutines.database.Task_tag
import it.matteopinna.myroutines.database.task.TaskSync
import kotlinx.serialization.json.Json
import it.matteopinna.myroutines.database.Task as TaskRow

/**
 * Versioned sync DTOs, kept apart from both the domain model and the local schema (spec §15). Those of
 * the tables only the projects write are in feature/projects (ADR 0018); [VERSION] covers both.
 */
object SyncPayloads {
    const val TASK = TaskSync.ENTITY
    const val CHECKLIST_ITEM = "checklist_item"
    const val INBOX_ITEM = "inbox_item"
    const val CATEGORY = "category"
    const val TAG = "tag"
    const val TASK_TAG = "task_tag"
    const val TASK_RECURRENCE = "task_recurrence"
    const val TASK_DEPENDENCY = "task_dependency"
    const val PROJECT_TAG = "project_tag"
    const val CUSTOM_FIELD = "custom_field"
    const val CUSTOM_FIELD_VALUE = "custom_field_value"
    const val ITEM_TEMPLATE = "item_template"

    /**
     * 2: tasks carry projectId and categoryId; projects, categories and tags added. 3: task tier.
     * 4: series and dependencies. 5: task context and energy. 6: task milestone, project milestones and links.
     * 7: project parent, project tags and history, custom fields and values, templates. 8: dependency operator.
     * 9: custom fields of one task or project.
     */
    const val VERSION = 9L

    private val json = Json { encodeDefaults = true }

    fun task(row: TaskRow): String = TaskSync.payload(row)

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
                row.entity_id,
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
                parentId = row.parent_id,
                section = row.section,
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
