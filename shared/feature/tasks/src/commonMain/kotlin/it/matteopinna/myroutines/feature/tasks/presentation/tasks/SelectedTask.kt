package it.matteopinna.myroutines.feature.tasks.presentation.tasks

/** The task open in the editor, if any, and what the editor can do with the selection. */
internal class SelectedTask(
    val trail: List<String>,
    private val onTrail: (List<String>) -> Unit,
    val onStartTimer: (String) -> Unit,
    /** The task just made with "Nuova attività", while its first form is open. */
    val newId: String? = null,
    val onCreated: () -> Unit = {},
    /** Whether the open task is in its form (a page of its own) rather than being read. */
    val onEditing: (Boolean) -> Unit = {},
    /** The task asked for from another page to be filled in at once. */
    val editId: String? = null,
    val onEditStarted: () -> Unit = {},
) {
    val id: String? get() = trail.lastOrNull()

    /** A subtask opened from the editor: back returns to the task it belongs to. */
    fun openSubtask(subtaskId: String) = onTrail(trail + subtaskId)

    /** One step back: the parent task, or the list. */
    fun back() = onTrail(trail.dropLast(1))
}
