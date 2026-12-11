package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.CancelButton
import it.matteopinna.myroutines.designsystem.component.EditorScaffold
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.editorMode
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.close
import it.matteopinna.myroutines.feature.routines.resources.delete
import it.matteopinna.myroutines.feature.routines.resources.duplicate
import it.matteopinna.myroutines.feature.routines.resources.edit_routine
import it.matteopinna.myroutines.feature.routines.resources.new_routine
import it.matteopinna.myroutines.feature.routines.resources.save
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** A routine (spec §4): its page and the form saved with "Salva". [routineId] blank creates one. */
@Composable
internal fun RoutineEditor(
    routineId: String,
    onClose: () -> Unit,
    onSaved: (String) -> Unit,
    onOpenRun: (String) -> Unit,
    onDuplicated: (String) -> Unit,
    prefill: InboxDraft? = null,
    onEditingChange: (Boolean) -> Unit = {},
) {
    val viewModel =
        koinViewModel<RoutineEditorViewModel>(key = "routine-editor-$routineId-${prefill?.requestId.orEmpty()}") {
            parametersOf(*listOfNotNull(routineId, prefill).toTypedArray())
        }
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    var confirmDelete by remember { mutableStateOf(false) }
    val dirty by viewModel.dirty.collectAsStateWithLifecycle()
    val mode = editorMode(routineId, viewModel.isNew, dirty, viewModel::discard, onClose)
    LaunchedEffect(mode.editing) { onEditingChange(mode.editing) }
    var showingHistory by remember(routineId) { mutableStateOf(false) }
    val routine = draft ?: return
    val spacing = AppTheme.spacing
    val firstDays by viewModel.firstDays.collectAsStateWithLifecycle()
    val save = { first: LocalDate? ->
        viewModel.save(first) {
            mode.done()
            onSaved(it)
        }
    }

    if (mode.editing) {
        EditorScaffold(
            title = stringResource(if (viewModel.isNew) Res.string.new_routine else Res.string.edit_routine),
            backLabel = stringResource(Res.string.close),
            onBack = mode.leave,
            actions = {
                CancelButton(mode.leave)
                Button(onClick = { save(null) }) { Text(stringResource(Res.string.save)) }
            },
            primary = { RoutineMainFields(routine, viewModel) },
            secondary = { RoutineSideFields(routine, viewModel, onDuplicated) },
        )
    } else {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.pageHorizontal, vertical = spacing.pageTop)
                .widthIn(max = 760.dp),
            verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
        ) {
            RoutineEditorHeader(
                onClose = mode.leave,
                onHistory = { showingHistory = true },
                onDuplicate = { viewModel.duplicate(onDuplicated) },
                onDelete = { confirmDelete = true },
                onEdit = mode.edit,
            )
            RoutinePage(routine)
            RoutineFigures(routineId)
            Spacer(Modifier.height(48.dp))
        }
    }

    if (showingHistory) {
        RoutineHistoryDialog(routineId, onDismiss = { showingHistory = false }) {
            showingHistory = false
            onOpenRun(it)
        }
    }
    if (firstDays.isNotEmpty()) {
        FirstDayDialog(firstDays, viewModel.today, onDismiss = viewModel::cancelFirstDay) { save(it) }
    }
    if (confirmDelete) {
        DeleteRoutineDialog(
            onDismiss = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                viewModel.delete(onClose)
            },
        )
    }
}
