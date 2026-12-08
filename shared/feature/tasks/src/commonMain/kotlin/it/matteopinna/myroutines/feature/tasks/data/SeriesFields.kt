package it.matteopinna.myroutines.feature.tasks.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import it.matteopinna.myroutines.database.Task as TaskRow

/** The content an occurrence passes on to the next ones. Days are not here: each occurrence has its own. */
@Serializable
internal data class SeriesFields(
    val title: String,
    val notes: String,
    val priority: Long,
    val asap: Long,
    val hardDeadline: Long,
    val estimate: Long?,
    val projectId: String?,
    val categoryId: String?,
    val tier: String,
    val context: String?,
    val energy: String?,
    val milestoneId: String?,
    val placeId: String?,
    val nextPlaceId: String?,
    val estimateMin: Long?,
    val estimateMax: Long?,
    val opportunistic: Long,
    val difficulty: Long?,
    val size: String,
    val plannedMinute: Long?,
    val dueMinute: Long?,
    val canAnticipate: Long,
    val tagIds: List<String>,
) {
    /** [row] as the next occurrence should read it. */
    fun onto(row: TaskRow): TaskRow =
        row.copy(
            title = title,
            notes = notes,
            priority = priority,
            asap = asap,
            hard_deadline = hardDeadline,
            estimate_minutes = estimate,
            project_id = projectId,
            category_id = categoryId,
            tier = tier,
            context = context,
            energy = energy,
            milestone_id = milestoneId,
            place_id = placeId,
            next_place_id = nextPlaceId,
            estimate_min_minutes = estimateMin,
            estimate_max_minutes = estimateMax,
            opportunistic = opportunistic,
            difficulty = difficulty,
            size = size,
            planned_minute = plannedMinute,
            due_minute = dueMinute,
            can_anticipate = canAnticipate,
        )

    companion object {
        val json =
            Json {
                encodeDefaults = true
                ignoreUnknownKeys = true
            }

        fun of(row: TaskRow, tagIds: List<String>) =
            SeriesFields(
                title = row.title,
                notes = row.notes,
                priority = row.priority,
                asap = row.asap,
                hardDeadline = row.hard_deadline,
                estimate = row.estimate_minutes,
                projectId = row.project_id,
                categoryId = row.category_id,
                tier = row.tier,
                context = row.context,
                energy = row.energy,
                milestoneId = row.milestone_id,
                placeId = row.place_id,
                nextPlaceId = row.next_place_id,
                estimateMin = row.estimate_min_minutes,
                estimateMax = row.estimate_max_minutes,
                opportunistic = row.opportunistic,
                difficulty = row.difficulty,
                size = row.size,
                plannedMinute = row.planned_minute,
                dueMinute = row.due_minute,
                canAnticipate = row.can_anticipate,
                tagIds = tagIds,
            )

        fun encode(fields: SeriesFields): String = json.encodeToString(serializer(), fields)

        fun decode(text: String): SeriesFields? =
            text.takeIf { it.isNotEmpty() }?.let { json.decodeFromString(serializer(), it) }
    }
}
