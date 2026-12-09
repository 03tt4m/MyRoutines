package it.matteopinna.myroutines.app.navigation

import it.matteopinna.myroutines.feature.search.domain.SearchKind

/**
 * Section where a search hit lives. Only tasks open their own detail for now; the other sections open
 * on their usual view.
 */
fun SearchKind.destination(): Destination =
    when (this) {
        SearchKind.TASK -> Destination.TASKS
        SearchKind.PROJECT -> Destination.PROJECTS
        SearchKind.ROUTINE -> Destination.ROUTINES
        SearchKind.EVENT -> Destination.CALENDAR
        SearchKind.GOAL -> Destination.GOALS
        SearchKind.ACTIVITY -> Destination.TIMER
        SearchKind.INBOX, SearchKind.NOTE -> Destination.INBOX
    }
