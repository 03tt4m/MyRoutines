package it.matteopinna.myroutines.feature.calendar.presentation

import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EditScope
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEvent
import it.matteopinna.myroutines.feature.calendar.domain.seriesEditScopes

internal fun seriesScopesFor(stored: GoogleEvent?, edited: CalendarEvent?): List<EditScope>? {
    val original = stored?.takeIf { it.occurrence } ?: return null
    if (edited == null || edited == original.event) return null
    return seriesEditScopes(original.event, edited, ruleKnown = original.seriesRecurrence != null)
}
