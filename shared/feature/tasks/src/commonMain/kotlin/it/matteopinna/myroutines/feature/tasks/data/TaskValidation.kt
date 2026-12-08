package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.feature.tasks.domain.DIFFICULTY_RANGE
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.database.Task as TaskRow

/**
 * [stored] is the row being edited: a schedule rule it already breaks (an older version of the app can
 * move a deadline before the start) does not block the edit of other fields.
 */
internal fun validateTaskDetails(
    details: TaskDetails,
    stored: TaskRow? = null,
): Outcome.Failure? =
    basicProblem(details, stored) ?: estimateRangeProblem(details, stored) ?: timeProblem(details)

private val MINUTES_OF_DAY = 0 until 24 * 60

private fun timeProblem(details: TaskDetails): Outcome.Failure? =
    if (listOfNotNull(details.plannedMinute, details.dueMinute).all { it in MINUTES_OF_DAY }) {
        null
    } else {
        invalid("minute", "Time out of the day", AppError.Validation.Reason.OUT_OF_RANGE)
    }

/** A deadline moved before the start is refused only when the user touched one of the two. */
private fun basicProblem(
    details: TaskDetails,
    stored: TaskRow?,
): Outcome.Failure? {
    val startMoved =
        stored == null ||
            stored.start_date != details.startDate?.toString() ||
            stored.due_date != details.dueDate?.toString()
    return when {
        details.title.isBlank() -> {
            invalid("title", "Title is required", AppError.Validation.Reason.MISSING_TEXT)
        }

        (details.estimateMinutes ?: 0) < 0 -> {
            invalid("estimateMinutes", "Negative estimate", AppError.Validation.Reason.OUT_OF_RANGE)
        }

        startMoved && details.startsAfterDue -> {
            invalid("startDate", "Start after the deadline", AppError.Validation.Reason.END_BEFORE_START)
        }

        earliestMoved(details, stored) && details.earliestAfterDue -> {
            invalid("earliestDate", "Not before after the deadline", AppError.Validation.Reason.END_BEFORE_START)
        }

        remainingChanged(details, stored) && (details.remainingMinutes ?: 0) < 0 -> {
            invalid("remainingMinutes", "Negative time left", AppError.Validation.Reason.OUT_OF_RANGE)
        }

        else -> {
            null
        }
    }
}

private fun earliestMoved(details: TaskDetails, stored: TaskRow?): Boolean =
    stored == null ||
        stored.earliest_date != details.earliestDate?.toString() ||
        stored.due_date != details.dueDate?.toString()

private fun remainingChanged(details: TaskDetails, stored: TaskRow?): Boolean =
    stored == null || stored.remaining_minutes?.toInt() != details.remainingMinutes

private fun estimateRangeProblem(
    details: TaskDetails,
    stored: TaskRow?,
): Outcome.Failure? {
    val rangeChanged =
        stored == null ||
            stored.estimate_min_minutes?.toInt() != details.estimateMinMinutes ||
            stored.estimate_max_minutes?.toInt() != details.estimateMaxMinutes
    val difficultyChanged = stored == null || stored.difficulty?.toInt() != details.difficulty
    return when {
        rangeChanged && listOfNotNull(details.estimateMinMinutes, details.estimateMaxMinutes).any { it <= 0 } -> {
            invalid("estimateRange", "Estimate must be positive", AppError.Validation.Reason.OUT_OF_RANGE)
        }

        rangeChanged && details.hasInvertedEstimate -> {
            invalid("estimateRange", "Minimum above maximum", AppError.Validation.Reason.END_BEFORE_START)
        }

        difficultyChanged && details.difficulty != null && details.difficulty !in DIFFICULTY_RANGE -> {
            invalid("difficulty", "Difficulty out of range", AppError.Validation.Reason.OUT_OF_RANGE)
        }

        else -> {
            null
        }
    }
}

private fun invalid(field: String, message: String, reason: AppError.Validation.Reason): Outcome.Failure =
    Outcome.Failure(AppError.Validation(field, message, reason))
