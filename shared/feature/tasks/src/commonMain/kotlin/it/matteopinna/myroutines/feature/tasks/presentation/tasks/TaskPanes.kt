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

/** The task open in the editor, if any, and what the editor can do with the selection. */
internal class SelectedTask(
    val id: String?,
    val select: (String?) -> Unit,
    val onStartTimer: (String) -> Unit,
)

@Composable
private fun SelectedTaskEditor(
    id: String,
    selection: SelectedTask,
) {
    TaskEditor(
        taskId = id,
        onClose = { selection.select(null) },
        onOpenSubtask = { selection.select(it) },
        onStartTimer = selection.onStartTimer,
    )
}

/** The board or timeline takes the whole width; the editor opens beside it only while a task is open. */
@Composable
internal fun FullWidthPanes(
    list: @Composable (Modifier) -> Unit,
    selection: SelectedTask,
    editorWidth: Dp,
) {
    Row(Modifier.fillMaxSize()) {
        list(Modifier.weight(1f).fillMaxHeight())
        val id = selection.id
        if (id != null) {
            Box(Modifier.width(editorWidth).fillMaxHeight().padding(start = AppTheme.spacing.cardGap)) {
                SelectedTaskEditor(id, selection)
            }
        }
    }
}

@Composable
internal fun ListAndDetailPanes(
    list: @Composable (Modifier) -> Unit,
    selection: SelectedTask,
    listWidth: Dp,
) {
    Row(Modifier.fillMaxSize()) {
        list(Modifier.width(listWidth).fillMaxHeight())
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

/** Narrow window or phone: the editor replaces the list, and back returns to it. */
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
        BackHandler { selection.select(null) }
        SelectedTaskEditor(id, selection)
    }
}
