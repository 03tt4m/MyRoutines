package it.matteopinna.myroutines.feature.tasks.data

import kotlinx.serialization.Serializable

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
    val entityId: String? = null,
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
    val parentId: String? = null,
    val section: String = "",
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
