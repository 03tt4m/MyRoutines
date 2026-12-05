package it.matteopinna.myroutines.feature.calendar.domain

import it.matteopinna.myroutines.core.error.AppError

internal fun CalendarEvent.problem(): AppError.Validation? {
    val start = startTime
    val end = endTime
    return when {
        title.isBlank() -> {
            AppError.Validation("title", "Title is empty", AppError.Validation.Reason.MISSING_TEXT)
        }

        endDate < startDate -> {
            AppError.Validation("end", "Ends before it starts", AppError.Validation.Reason.END_BEFORE_START)
        }

        (start == null) != (end == null) -> {
            AppError.Validation("end", "Only one of the times is set", AppError.Validation.Reason.INVALID)
        }

        start != null && end != null && endDate == startDate && end <= start -> {
            AppError.Validation("end", "Ends before it starts", AppError.Validation.Reason.END_BEFORE_START)
        }

        recurrence.interval !in 1..Recurrence.MAX_INTERVAL -> {
            AppError.Validation("interval", "Out of range", AppError.Validation.Reason.OUT_OF_RANGE)
        }

        recurrence.frequency == Frequency.WEEKLY && recurrence.days.isEmpty() -> {
            AppError.Validation("days", "No day of the week", AppError.Validation.Reason.INVALID)
        }

        recurrence.until?.let { it < startDate } == true -> {
            AppError.Validation("until", "Ends before it starts", AppError.Validation.Reason.END_BEFORE_START)
        }

        recurrence.count != null && recurrence.count !in 1..Recurrence.MAX_COUNT -> {
            AppError.Validation("count", "Out of range", AppError.Validation.Reason.OUT_OF_RANGE)
        }

        recurrence.count != null && recurrence.until != null -> {
            AppError.Validation(
                "count",
                "A series cannot have both a count and an end date",
                AppError.Validation.Reason.INVALID,
            )
        }

        recurrence.weekdayOrdinal != null &&
            (
                recurrence.frequency != Frequency.MONTHLY ||
                    recurrence.days.size != 1 ||
                    recurrence.weekdayOrdinal !in -5..5 ||
                    recurrence.weekdayOrdinal == 0
            ) -> {
            AppError.Validation("weekdayOrdinal", "Unsupported monthly weekday", AppError.Validation.Reason.INVALID)
        }

        recurrence.bySetPosition != null &&
            (
                recurrence.frequency != Frequency.MONTHLY ||
                    recurrence.days.isEmpty() ||
                    recurrence.bySetPosition !in -5..5 ||
                    recurrence.bySetPosition == 0 ||
                    recurrence.weekdayOrdinal != null
            ) -> {
            AppError.Validation("bySetPosition", "Unsupported monthly position", AppError.Validation.Reason.INVALID)
        }

        else -> {
            null
        }
    }
}
