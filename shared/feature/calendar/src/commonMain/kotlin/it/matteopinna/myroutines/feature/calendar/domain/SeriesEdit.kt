package it.matteopinna.myroutines.feature.calendar.domain

/**
 * Which events a change to one occurrence of a Google series may be saved to, as Google Calendar asks on save.
 * A new rule cannot apply to a single occurrence. The series, whole or from this occurrence on, cannot take a
 * change of "all day" (nor of the length of an all-day event), and its day moves only when the app understands
 * its rule ([ruleKnown]). Empty when the changes made together fit no choice.
 */
fun seriesEditScopes(original: CalendarEvent, edited: CalendarEvent, ruleKnown: Boolean): List<EditScope> {
    val ruleChanged = edited.recurrence != original.recurrence
    val allDayChanged = edited.allDay != original.allDay
    val allDayLengthChanged = edited.allDay && edited.spanDays != original.spanDays
    val dayMoved = edited.startDate != original.startDate
    val seriesRefused = allDayChanged || allDayLengthChanged || (dayMoved && !ruleKnown)
    return listOfNotNull(
        EditScope.THIS.takeUnless { ruleChanged },
        EditScope.FOLLOWING.takeUnless { seriesRefused },
        EditScope.ALL.takeUnless { seriesRefused },
    )
}

/**
 * This edit of an occurrence as a change to its whole series: when the user moved the day and left the rule
 * alone, the weekdays and the end date of the rule move by the same number of days.
 */
fun CalendarEvent.asSeriesEdit(original: CalendarEvent): CalendarEvent {
    if (recurrence != original.recurrence) return this
    return copy(recurrence = original.withSeriesStart(startDate, startTime).recurrence)
}
