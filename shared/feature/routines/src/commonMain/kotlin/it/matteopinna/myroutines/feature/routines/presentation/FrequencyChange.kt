package it.matteopinna.myroutines.feature.routines.presentation

import it.matteopinna.myroutines.feature.routines.domain.Routine
import kotlinx.datetime.LocalDate

/** A save that changes how often the routine repeats: days gone by keep the rule they had. */
internal class FrequencyChange(
    private val draft: Routine,
    stored: Routine?,
    private val today: LocalDate,
) {
    private val old = stored?.schedule?.takeUnless { draft.schedule.sameRule(it) }

    /** The days the new rule can start from; empty when nothing changes. */
    val options: List<LocalDate> = if (old == null) emptyList() else draft.schedule.firstDayOptions(today)

    /** The routine to save, with [first] as the first day of the new rule. */
    fun apply(first: LocalDate?): Routine {
        val before = old ?: return draft
        return draft.copy(schedule = draft.schedule.replacing(before, today, first ?: options.firstOrNull() ?: today))
    }
}
