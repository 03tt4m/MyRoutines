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
    )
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
