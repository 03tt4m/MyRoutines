package it.matteopinna.myroutines.feature.projects.presentation

import it.matteopinna.myroutines.feature.projects.domain.ChecklistChoice
import it.matteopinna.myroutines.feature.projects.domain.ProjectLink
import it.matteopinna.myroutines.feature.projects.domain.RoutineChoice

/** Callbacks of the documents view; the two link ones return false when the address is not valid. */
internal class DocsActions(
    val onAddLink: (title: String, address: String) -> Boolean,
    val onUpdateLink: (ProjectLink, title: String, address: String?) -> Boolean,
    val onLinkRoutine: (RoutineChoice) -> Unit,
    val onLinkChecklist: (ChecklistChoice) -> Unit,
    val onOpenChecklist: (String) -> Unit,
    val onRemove: (ProjectLink) -> Unit,
    val onOpenFailed: () -> Unit,
    val onOpenRoutines: () -> Unit,
    val uploading: Boolean,
    val onAttachFile: () -> Unit,
)
