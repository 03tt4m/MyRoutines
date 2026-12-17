package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.id.UuidV7Generator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlinx.datetime.LocalDate

/**
 * The ids of the rows of a repetition: every device works out the same ones, so two that create the same
 * repetition on their own end up with one task after the sync, not two.
 */
internal class OccurrenceIds(
    private val database: MyRoutinesDatabase,
) {
    /**
     * The task of [day]. One already used, by an occurrence taken back or deleted for good, is not used again:
     * the next free one, which devices that hold the same rows agree on.
     */
    fun task(recurrenceId: String, seriesCreatedAt: Long, day: LocalDate): String =
        generateSequence(0) { it + 1 }
            .map { derived(seriesCreatedAt, "occurrence:$recurrenceId:$day:$it") }
            .first { isFree(it) }

    /** A tag, checklist item or prerequisite copied from [sourceId] onto [taskId]. */
    fun child(seriesCreatedAt: Long, taskId: String, sourceId: String): String =
        derived(seriesCreatedAt, "child:$taskId:$sourceId")

    private fun derived(millis: Long, seed: String) = UuidV7Generator.derived(millis, seed)

    private fun isFree(id: String): Boolean =
        database.taskQueries.selectById(id).executeAsOneOrNull() == null &&
            database.purgedRowQueries.selectById(id).executeAsOneOrNull() == null
}
