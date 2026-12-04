package it.matteopinna.myroutines.feature.projects.data

import it.matteopinna.myroutines.database.Project_event
import it.matteopinna.myroutines.database.Project_link
import it.matteopinna.myroutines.database.Project_milestone
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import it.matteopinna.myroutines.database.Project as ProjectRow

/**
 * Sync DTOs of the tables only the projects write. Their version is `SyncPayloads.VERSION`, shared with
 * the other tables of the tasks area: raise it there when a payload here changes.
 */
internal object ProjectPayloads {
    const val PROJECT = "project"
    const val PROJECT_MILESTONE = "project_milestone"
    const val PROJECT_LINK = "project_link"
    const val PROJECT_EVENT = "project_event"

    private val json = Json { encodeDefaults = true }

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
}

@Serializable
private data class ProjectPayload(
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
private data class ProjectEventPayload(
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
private data class MilestonePayload(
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
private data class LinkPayload(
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
