package it.matteopinna.myroutines.feature.tasks.presentation.tasks

/** The task open in the editor, if any, and what the editor can do with the selection. */
internal class SelectedTask(
    val id: String?,
    val select: (String?) -> Unit,
    val onStartTimer: (String) -> Unit,
)
