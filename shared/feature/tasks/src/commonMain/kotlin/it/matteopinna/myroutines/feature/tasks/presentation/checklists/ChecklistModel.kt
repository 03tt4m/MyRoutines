package it.matteopinna.myroutines.feature.tasks.presentation.checklists

import it.matteopinna.myroutines.core.checklist.ChecklistPlace

/** One entry of a task checklist or of a standalone one, as the editor shows it. */
data class ChecklistEntry(
    val place: ChecklistPlace,
    val title: String,
    val done: Boolean,
)

/** What the editor asks for; the screen that holds it stores the change. */
class ChecklistEvents(
    val onAdd: (title: String, parentId: String?, section: String) -> Unit,
    val onToggle: (id: String, done: Boolean) -> Unit,
    val onRename: (id: String, title: String) -> Unit,
    val onDelete: (id: String) -> Unit,
    val onArrange: (List<ChecklistPlace>) -> Unit,
    val onReset: () -> Unit,
)
