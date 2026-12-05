package it.matteopinna.myroutines.feature.calendar.domain

import it.matteopinna.myroutines.core.error.AppError

private const val MAX_MONTHLY_POSITION = 5

internal fun CalendarEvent.problem(): AppError.Validation? =
    whenProblem() ?: repetitionProblem() ?: weekdayOrdinalProblem() ?: setPositionProblem()

private fun CalendarEvent.whenProblem(): AppError.Validation? {
    val start = startTime
    val end = endTime
    return when {
        title.isBlank() -> {
            invalid("title", "Title is empty", AppError.Validation.Reason.MISSING_TEXT)
        }

        endDate < startDate -> {
            invalid("end", "Ends before it starts", AppError.Validation.Reason.END_BEFORE_START)
        }

        (start == null) != (end == null) -> {
            invalid("end", "Only one of the times is set", AppError.Validation.Reason.INVALID)
        }

        start != null && end != null && endDate == startDate && end <= start -> {
            invalid("end", "Ends before it starts", AppError.Validation.Reason.END_BEFORE_START)
        }

        else -> {
            null
        }
    }
}

private fun CalendarEvent.repetitionProblem(): AppError.Validation? =
    when {
        recurrence.interval !in 1..Recurrence.MAX_INTERVAL -> {
            invalid("interval", "Out of range", AppError.Validation.Reason.OUT_OF_RANGE)
        }

        recurrence.frequency == Frequency.WEEKLY && recurrence.days.isEmpty() -> {
            invalid("days", "No day of the week", AppError.Validation.Reason.INVALID)
        }

        recurrence.until?.let { it < startDate } == true -> {
            invalid("until", "Ends before it starts", AppError.Validation.Reason.END_BEFORE_START)
        }

        recurrence.count != null && recurrence.count !in 1..Recurrence.MAX_COUNT -> {
            invalid("count", "Out of range", AppError.Validation.Reason.OUT_OF_RANGE)
        }

        recurrence.count != null && recurrence.until != null -> {
            invalid("count", "A series cannot have both a count and an end date", AppError.Validation.Reason.INVALID)
        }

        else -> {
            null
        }
    }

private fun CalendarEvent.weekdayOrdinalProblem(): AppError.Validation? {
    val ordinal = recurrence.weekdayOrdinal ?: return null
    val supported =
        recurrence.frequency == Frequency.MONTHLY && recurrence.days.size == 1 && ordinal.isMonthlyPosition()
    if (supported) return null
    return invalid("weekdayOrdinal", "Unsupported monthly weekday", AppError.Validation.Reason.INVALID)
}

private fun CalendarEvent.setPositionProblem(): AppError.Validation? {
    val position = recurrence.bySetPosition ?: return null
    val monthly = recurrence.frequency == Frequency.MONTHLY && recurrence.days.isNotEmpty()
    if (monthly && position.isMonthlyPosition() && recurrence.weekdayOrdinal == null) return null
    return invalid("bySetPosition", "Unsupported monthly position", AppError.Validation.Reason.INVALID)
}

/** Which occurrence in a month, counted from the start (1 to 5) or from the end (-1 to -5). */
private fun Int.isMonthlyPosition(): Boolean = this != 0 && this in -MAX_MONTHLY_POSITION..MAX_MONTHLY_POSITION

private fun invalid(
    field: String,
    message: String,
    reason: AppError.Validation.Reason,
) = AppError.Validation(field, message, reason)
