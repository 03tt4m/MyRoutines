package it.matteopinna.myroutines.database.ledger

import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.ceil

/** Learns typical task durations from the Activity Ledger (B3 part 1, spec §7). */
class TaskDurationLearner(
    private val database: MyRoutinesDatabase,
    private val settings: KeyValueStore,
) {
    /** On unless the device preference says otherwise. */
    fun observeEnabled(): Flow<Boolean> = settings.observe(ENABLED_KEY).map { it != "false" }

    /**
     * Returns the suggested estimate in minutes for a task, based on the median of real
     * recorded durations in the Activity Ledger for similar activities.
     *
     * Similarity is first tried by exact [taskId] (same recurring task), then by exact title
     * (case-insensitive). Returns null when there is not enough data (fewer than 2 entries).
     * A median shorter than a minute is suggested as one minute.
     */
    fun suggestedEstimateMinutes(taskId: String?, taskTitle: String): Int? {
        val rows = database.activityEntryQueries.selectCompletedWithTask().executeAsList()

        // Exact task match (recurring task completions).
        if (taskId != null) {
            val durations =
                rows
                    .filter { it.task_id == taskId }
                    .map { it.duration_ms }
            val median = medianOf(durations)
            if (median != null) return median
        }

        // Exact title match (case-insensitive).
        val titleLower = taskTitle.lowercase()
        val durations =
            rows
                .filter { it.title.lowercase() == titleLower }
                .map { it.duration_ms }
        return medianOf(durations)
    }

    private fun medianOf(durationsMs: List<Long>): Int? {
        if (durationsMs.size < 2) return null
        val sorted = durationsMs.sorted()
        val mid = sorted.size / 2
        val medianMs =
            if (sorted.size % 2 == 1) {
                sorted[mid]
            } else {
                ceil((sorted[mid - 1] + sorted[mid]).toDouble() / 2).toLong()
            }
        return (medianMs / MILLIS_PER_MINUTE).coerceIn(1L, MAX_MINUTES).toInt()
    }

    private companion object {
        /** Same key as `SettingKeys.plannerDurationLearning` in the app module. */
        const val ENABLED_KEY = "planner.duration_learning_enabled"
        const val MILLIS_PER_MINUTE = 60_000L

        /** The estimate field of the editor takes four digits. */
        const val MAX_MINUTES = 9_999L
    }
}
