package it.matteopinna.myroutines.feature.tasks.presentation.inbox

import it.matteopinna.myroutines.feature.tasks.domain.InboxHint
import kotlinx.datetime.LocalDate

/** A proposal with what its label needs; [today] is the day the proposal was computed on. */
data class InboxSuggestion(
    val hint: InboxHint,
    val projectName: String?,
    val today: LocalDate,
    /** Category and tags the proposal names, in this order. */
    val names: List<String> = emptyList(),
)
