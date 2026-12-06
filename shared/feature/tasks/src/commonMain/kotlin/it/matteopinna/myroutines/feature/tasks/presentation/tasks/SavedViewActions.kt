package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import it.matteopinna.myroutines.feature.tasks.domain.SavedTaskView

/** Callbacks of the saved views row. */
internal class SavedViewActions(
    val onApply: (SavedTaskView) -> Unit,
    val onSave: (String) -> Unit,
    val onDelete: (SavedTaskView) -> Unit,
)
