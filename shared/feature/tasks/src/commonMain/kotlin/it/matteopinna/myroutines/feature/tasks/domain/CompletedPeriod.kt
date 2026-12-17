package it.matteopinna.myroutines.feature.tasks.domain

import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/** How long ago a task was completed, as the list splits the completed ones. */
enum class CompletedPeriod { LAST_DAY, LAST_WEEK, EARLIER }

/**
 * The completed tasks split by period, the latest first; periods with nothing in them are left out. One whose
 * completion moment is unknown counts as old.
 */
fun byCompletionPeriod(tasks: List<Task>, now: Instant): List<Pair<CompletedPeriod, List<Task>>> {
    val periods =
        tasks
            .sortedByDescending { it.completedAt }
            .groupBy { task ->
                val at = task.completedAt
                when {
                    at == null -> CompletedPeriod.EARLIER
                    now - at < 1.days -> CompletedPeriod.LAST_DAY
                    now - at < 7.days -> CompletedPeriod.LAST_WEEK
                    else -> CompletedPeriod.EARLIER
                }
            }
    return CompletedPeriod.entries.mapNotNull { period -> periods[period]?.let { period to it } }
}
