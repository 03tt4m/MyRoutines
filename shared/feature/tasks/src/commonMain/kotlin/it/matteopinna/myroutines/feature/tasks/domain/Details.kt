package it.matteopinna.myroutines.feature.tasks.domain

import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.core.work.expectedMinutes
import kotlinx.datetime.LocalDate

/** Editable fields of a task. Null clears the value. */
data class TaskDetails(
    val title: String,
    val notes: String = "",
    val priority: Priority = Priority.NONE,
    val asap: Boolean = false,
    val dueDate: LocalDate? = null,
    val hardDeadline: Boolean = false,
    val plannedDate: LocalDate? = null,
    val estimateMinutes: Int? = null,
    val projectId: String? = null,
    val categoryId: String? = null,
    val tier: Tier = Tier.TARGET,
    val context: WorkContext? = null,
    val energy: Energy? = null,
    /** Kept only when it is a milestone of [projectId]. */
    val milestoneId: String? = null,
    /** Where the task takes place (spec §3 punto 25 Luoghi). */
    val placeId: String? = null,
    /** Where to go after this task (spec §3 punto 25 Luoghi). */
    val nextPlaceId: String? = null,
    /** Not after [dueDate]. */
    val startDate: LocalDate? = null,
    val preferredDate: LocalDate? = null,
    /** The range is read only when [estimateMinutes] is empty; the editor never fills both. */
    val estimateMinMinutes: Int? = null,
    val estimateMaxMinutes: Int? = null,
    val opportunistic: Boolean = false,
    /** From [DIFFICULTY_RANGE]; null when not said. */
    val difficulty: Int? = null,
    /** Not after [dueDate]. */
    val earliestDate: LocalDate? = null,
    /** The time left written by hand; null follows estimate and ledger. */
    val remainingMinutes: Int? = null,
) {
    val earliestAfterDue: Boolean get() = earliestDate != null && dueDate != null && earliestDate > dueDate

    /** Planned for a day the task cannot be done yet: allowed, but worth a warning. */
    val plannedTooEarly: Boolean
        get() = earliestDate != null && plannedDate != null && plannedDate < earliestDate

    val startsAfterDue: Boolean get() = startDate != null && dueDate != null && startDate > dueDate

    val hasInvertedEstimate: Boolean
        get() = estimateMinMinutes != null && estimateMaxMinutes != null && estimateMinMinutes > estimateMaxMinutes
}

val DIFFICULTY_RANGE = 1..5

/** The estimate as a range, starting from the fixed one: the two forms never hold values together. */
fun TaskDetails.asRangeEstimate(): TaskDetails =
    if (estimateMinutes == null) {
        this
    } else {
        copy(estimateMinutes = null, estimateMinMinutes = estimateMinutes.takeIf { it > 0 }, estimateMaxMinutes = null)
    }

/** The range turned into one value, the same the Planner would have used for it. */
fun TaskDetails.asFixedEstimate(): TaskDetails =
    copy(
        estimateMinutes = expectedMinutes(estimateMinutes, estimateMinMinutes, estimateMaxMinutes),
        estimateMinMinutes = null,
        estimateMaxMinutes = null,
    )

/**
 * What can be stored while the user is still typing: a start or "not before" day after the deadline, or a
 * minimum above the maximum, keeps the stored values of those fields, so the other edits are not lost with them.
 */
fun TaskDetails.storableOver(stored: Task): TaskDetails {
    var result = this
    if (result.startsAfterDue) {
        result =
            result.copy(startDate = stored.startDate, dueDate = stored.dueDate, hardDeadline = stored.hardDeadline)
    }
    if (result.earliestAfterDue) {
        result =
            result.copy(
                earliestDate = stored.earliestDate,
                dueDate = stored.dueDate,
                hardDeadline = stored.hardDeadline,
            )
    }
    if (result.hasInvertedEstimate) {
        result =
            result.copy(
                estimateMinutes = stored.estimateMinutes,
                estimateMinMinutes = stored.estimateMinMinutes,
                estimateMaxMinutes = stored.estimateMaxMinutes,
            )
    }
    return result
}

fun Task.details() =
    TaskDetails(
        title,
        notes,
        priority,
        asap,
        dueDate,
        hardDeadline,
        plannedDate,
        estimateMinutes,
        projectId,
        categoryId,
        tier,
        context,
        energy,
        milestoneId,
        placeId,
        nextPlaceId,
        startDate,
        preferredDate,
        estimateMinMinutes,
        estimateMaxMinutes,
        opportunistic,
        difficulty,
        earliestDate,
        timeLeft.writtenMinutes,
    )
