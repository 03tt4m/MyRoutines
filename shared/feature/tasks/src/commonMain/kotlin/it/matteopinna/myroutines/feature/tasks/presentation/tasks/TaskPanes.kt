package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.presentation.editor.TaskEditor
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.editor_select_hint
import org.jetbrains.compose.resources.stringResource

@Composable
private fun SelectedTaskEditor(
    id: String,
    selection: SelectedTask,
) {
    TaskEditor(
        taskId = id,
        onClose = selection::back,
        onOpenSubtask = selection::openSubtask,
        onStartTimer = selection.onStartTimer,
        isNew = id == selection.newId,
        onCreated = selection.onCreated,
        onEditingChange = selection.onEditing,
        startInForm = id == selection.editId,
        onFormStarted = selection.onEditStarted,
    )
}

/** The board or timeline takes the whole width; the task opens beside it to be read, and takes the page to be edited. */
@Composable
internal fun FullWidthPanes(
    list: @Composable (Modifier) -> Unit,
    selection: SelectedTask,
    editorWidth: Dp,
    writing: Boolean,
) {
    Row(Modifier.fillMaxSize()) {
        if (!writing) list(Modifier.weight(1f).fillMaxHeight())
        val id = selection.id
        if (id != null) {
            val size = if (writing) Modifier.weight(1f) else Modifier.width(editorWidth)
            Box(size.fillMaxHeight().padding(start = AppTheme.spacing.cardGap)) { SelectedTaskEditor(id, selection) }
        }
    }
}

/** List on the left, the selected task on the right to read; editing or creating one takes the whole page. */
@Composable
internal fun ListAndDetailPanes(
    list: @Composable (Modifier) -> Unit,
    selection: SelectedTask,
    listWidth: Dp,
    writing: Boolean,
) {
    Row(Modifier.fillMaxSize()) {
        if (!writing) list(Modifier.width(listWidth).fillMaxHeight())
        Box(Modifier.weight(1f).fillMaxHeight().padding(start = AppTheme.spacing.cardGap)) {
            val id = selection.id
            if (id == null) {
                EmptyState(stringResource(Res.string.editor_select_hint), Modifier.padding(top = 72.dp))
            } else {
                SelectedTaskEditor(id, selection)
            }
        }
    }
}

/** The editor is a page of its own: it replaces the list, and back returns to it. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun SinglePane(
    list: @Composable (Modifier) -> Unit,
    selection: SelectedTask,
) {
    val id = selection.id
    if (id == null) {
        list(Modifier.fillMaxSize())
    } else {
        BackHandler { selection.back() }
        SelectedTaskEditor(id, selection)
    }
}
