package it.matteopinna.myroutines.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/** Page or form: [leave] is "Annulla" and the back arrow, [edit] is "Modifica", [done] follows a save. */
class EditorMode(
    val editing: Boolean,
    val leave: () -> Unit,
    val edit: () -> Unit,
    val done: () -> Unit,
)

/**
 * What exists opens as a page and what is new as a form. Leaving the form of something new closes the
 * editor, otherwise it goes back to the page.
 */
@Composable
fun editorMode(
    key: String,
    isNew: Boolean,
    dirty: Boolean,
    onDiscard: () -> Unit,
    onClose: () -> Unit,
): EditorMode {
    var editing by rememberSaveable(key) { mutableStateOf(isNew) }
    val leave =
        if (editing) {
            unsavedChangesGuard(dirty) {
                onDiscard()
                if (isNew) onClose() else editing = false
            }
        } else {
            onClose
        }
    return EditorMode(editing, leave, edit = { editing = true }, done = { editing = false })
}
